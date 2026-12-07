<#
.SYNOPSIS
    Builds Ferrea and installs it on your phone or one of the emulators.

.DESCRIPTION
    Run with no parameters for a menu. Pass parameters to skip the menu (for scripts and Claude).
    The personal phone is never touched without -AllowPhone (or a yes in the menu).

.EXAMPLE
    .\deploy.ps1
.EXAMPLE
    .\deploy.ps1 -Target emu17 -Build debug -Launch
.EXAMPLE
    .\deploy.ps1 -Target emu13 -Build debug -Mode clean -Flags FORCE_ONBOARDING,FORCE_SUPPORT_CARD -Launch
.EXAMPLE
    .\deploy.ps1 -Target phone -Build signed -AllowPhone
.EXAMPLE
    .\deploy.ps1 -Status
#>
[CmdletBinding()]
param(
    # emu17 = Pixel 10 Pro emulator, emu13 = Pixel 6 emulator, phone = your own phone.
    [ValidateSet('emu17', 'emu13', 'phone')] [string]$Target,

    # debug = dev build; benchmark = release code (R8) signed with the debug key;
    # signed = release APK signed with the upload key (keystore and passwords in .env);
    # bundle = release AAB for Play, signed the same way; built only, so no -Target.
    # signed and bundle are copied to app\release\, where Android Studio's wizard puts them.
    [ValidateSet('debug', 'benchmark', 'signed', 'bundle')] [string]$Build,

    # update keeps app data; clean uninstalls first and deletes it.
    [ValidateSet('update', 'clean')] [string]$Mode = 'update',

    # Debug only. The exact DevFlags to switch on for this build; every other flag is off.
    # Leave it out to build DevFlags.kt as it is. DevFlags.kt is restored after the build.
    [string[]]$Flags,

    [switch]$Launch,

    # Required to install on the personal phone without the menu.
    [switch]$AllowPhone,

    # Print connected devices and exit.
    [switch]$Status,

    # Print what would happen without building or installing.
    [switch]$DryRun,

    # One-shot presets for the personal phone, with no questions: update install, data kept, launch.
    # phone-release = signed release APK; phone-debug = debug with DevFlags.kt as it is.
    [ValidateSet('phone-release', 'phone-debug')] [string]$Quick
)

$ErrorActionPreference = 'Stop'
$Root = $PSScriptRoot
$AppId = 'com.liftinglog.tracker'
$DevFlagsPath = Join-Path $Root 'app\src\main\java\com\ghisa\app\DevFlags.kt'

$Sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$localProps = Join-Path $Root 'local.properties'
if (Test-Path $localProps) {
    $line = Get-Content $localProps | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
    if ($line) { $Sdk = ($line -replace '^sdk\.dir=', '') -replace '\\:', ':' -replace '\\\\', '\' }
}
$Adb = Join-Path $Sdk 'platform-tools\adb.exe'
$EmulatorExe = Join-Path $Sdk 'emulator\emulator.exe'

$Targets = [ordered]@{
    emu17 = @{ Label = 'Emulator  Pixel 10 Pro, Android 17'; Avd = 'Android_17_-_Pixel_10_Pro' }
    emu13 = @{ Label = 'Emulator  Pixel 6, Android 13'; Avd = 'Android_13_-_Pixel_6' }
    phone = @{ Label = 'Phone     your own, USB or wireless'; Avd = $null }
}

$Builds = [ordered]@{
    debug     = @{ Label = 'Debug              dev flags available'; Task = ':app:assembleDebug'; Apk = 'app\build\outputs\apk\debug\app-debug.apk' }
    benchmark = @{ Label = 'Release code       R8 on, debug key, can update a debug install'; Task = ':app:assembleBenchmark'; Apk = 'app\build\outputs\apk\benchmark\app-benchmark.apk' }
    signed    = @{ Label = 'Signed release     app-release.apk, upload key'; Task = ':app:assembleRelease'; Out = 'app\build\outputs\apk\release\app-release.apk'; Apk = 'app\release\app-release.apk'; Signed = $true }
    bundle    = @{ Label = 'Play bundle        app-release.aab for upload, no install'; Task = ':app:bundleRelease'; Out = 'app\build\outputs\bundle\release\app-release.aab'; Apk = 'app\release\app-release.aab'; Signed = $true; NoInstall = $true }
}
$EnvPath = Join-Path $Root '.env'

# ---------- helpers ----------

# Release signing from .env, passed to Gradle the same way Android Studio's wizard does.
function Get-SigningArgs {
    if (-not (Test-Path $EnvPath)) { throw 'No .env in the project root. It needs FERREA_KEYSTORE_PATH, FERREA_KEYSTORE_PASSWORD, FERREA_KEY_ALIAS and FERREA_KEY_PASSWORD.' }
    $vars = @{}
    foreach ($l in Get-Content $EnvPath) {
        if ($l -match '^\s*([A-Z_]+)\s*=\s*(.*?)\s*$') { $vars[$Matches[1]] = $Matches[2] }
    }
    foreach ($k in 'FERREA_KEYSTORE_PATH', 'FERREA_KEYSTORE_PASSWORD', 'FERREA_KEY_ALIAS', 'FERREA_KEY_PASSWORD') {
        if (-not $vars[$k]) { throw "$k is empty in .env." }
    }
    if (-not (Test-Path $vars.FERREA_KEYSTORE_PATH)) { throw "Keystore not found: $($vars.FERREA_KEYSTORE_PATH)" }
    return @(
        "-Pandroid.injected.signing.store.file=$($vars.FERREA_KEYSTORE_PATH)",
        "-Pandroid.injected.signing.store.password=$($vars.FERREA_KEYSTORE_PASSWORD)",
        "-Pandroid.injected.signing.key.alias=$($vars.FERREA_KEY_ALIAS)",
        "-Pandroid.injected.signing.key.password=$($vars.FERREA_KEY_PASSWORD)",
        # Keeps the passwords out of Gradle's configuration cache on disk.
        '--no-configuration-cache'
    )
}

function Write-Step($text) { Write-Host "`n> $text" -ForegroundColor Cyan }
function Write-Warn($text) { Write-Host "  $text" -ForegroundColor Yellow }

# Runs a native tool without PowerShell turning its stderr into errors. Returns its output lines.
function Invoke-Native {
    param([string]$Exe, [string[]]$Arguments)
    $old = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { $out = & $Exe @Arguments 2>&1 | ForEach-Object { "$_" } }
    finally { $ErrorActionPreference = $old }
    return $out
}

function Get-Devices {
    $lines = Invoke-Native $Adb @('devices')
    foreach ($l in $lines) {
        if ($l -notmatch '^(\S+)\s+(device|unauthorized|offline)\s*$') { continue }
        $serial = $Matches[1]; $state = $Matches[2]
        $isEmu = $serial -like 'emulator-*'
        $avd = $null
        if ($isEmu -and $state -eq 'device') {
            $avd = (Invoke-Native $Adb @('-s', $serial, 'emu', 'avd', 'name') | Select-Object -First 1)
            if ($avd) { $avd = $avd.Trim() }
        }
        [pscustomobject]@{
            Serial     = $serial
            State      = $state
            IsEmulator = $isEmu
            Avd        = $avd
            Wireless   = (-not $isEmu) -and ($serial -match '_adb-tls-connect|:\d+$')
        }
    }
}

function Get-TargetDevice($key, $devices) {
    $t = $Targets[$key]
    if ($t.Avd) { return $devices | Where-Object { $_.Avd -eq $t.Avd } | Select-Object -First 1 }
    return $devices | Where-Object { -not $_.IsEmulator } | Sort-Object { $_.State -ne 'device' } | Select-Object -First 1
}

function Show-Status {
    $devices = @(Get-Devices)
    Write-Host ''
    foreach ($key in $Targets.Keys) {
        $d = Get-TargetDevice $key $devices
        $state = if (-not $d) {
            if ($key -eq 'phone') { 'not connected' } else { 'not running' }
        } elseif ($d.State -ne 'device') {
            "$($d.State) ($($d.Serial))"
        } elseif ($d.Wireless) {
            "connected, wireless"
        } else {
            "connected ($($d.Serial))"
        }
        $color = if ($d -and $d.State -eq 'device') { 'Green' } else { 'DarkGray' }
        Write-Host ("  {0,-6} {1,-38} {2}" -f $key, $Targets[$key].Label, $state) -ForegroundColor $color
    }
}

function Wait-ForBoot($serial) {
    for ($i = 0; $i -lt 120; $i++) {
        $booted = Invoke-Native $Adb @('-s', $serial, 'shell', 'getprop', 'sys.boot_completed') | Select-Object -First 1
        if ("$booted".Trim() -eq '1') { return }
        Start-Sleep -Seconds 3
    }
    throw "Emulator $serial did not finish booting."
}

function Resolve-Serial($key, [bool]$interactive) {
    $devices = @(Get-Devices)
    $d = Get-TargetDevice $key $devices

    if ($key -eq 'phone') {
        if ($d -and $d.State -eq 'unauthorized') { throw 'The phone is connected but not authorized. Accept the USB debugging prompt on it and try again.' }
        if (-not $d -and $interactive) {
            Write-Warn 'Phone not found. Plug in USB, or open Wireless debugging on the phone.'
            $addr = Read-Host '  Enter ip:port to connect wirelessly, or press Enter to retry'
            if ($addr) { Invoke-Native $Adb @('connect', $addr) | ForEach-Object { Write-Host "  $_" } }
            $d = Get-TargetDevice $key @(Get-Devices)
        }
        if (-not $d -or $d.State -ne 'device') { throw 'Phone not connected.' }
        return $d.Serial
    }

    if ($d) { return $d.Serial }

    $avd = $Targets[$key].Avd
    Write-Step "Starting emulator $avd (a cold boot takes a few minutes)"
    Start-Process -FilePath $EmulatorExe -ArgumentList @('-avd', $avd) -WindowStyle Minimized | Out-Null
    for ($i = 0; $i -lt 120; $i++) {
        Start-Sleep -Seconds 3
        $d = Get-TargetDevice $key @(Get-Devices)
        if ($d -and $d.State -eq 'device') { break }
    }
    if (-not $d) { throw "Emulator $avd did not appear in adb." }
    Wait-ForBoot $d.Serial
    return $d.Serial
}

function Get-DevFlags {
    $text = [IO.File]::ReadAllText($DevFlagsPath)
    $result = [ordered]@{}
    foreach ($m in [regex]::Matches($text, 'val\s+(\w+)\s*=\s*BuildConfig\.DEBUG\s*&&\s*(true|false)')) {
        $result[$m.Groups[1].Value] = $m.Groups[2].Value -eq 'true'
    }
    return $result
}

function Set-DevFlags([string[]]$on) {
    $text = [IO.File]::ReadAllText($DevFlagsPath)
    $known = (Get-DevFlags).Keys
    foreach ($f in $on) { if ($known -notcontains $f) { throw "Unknown flag $f. Known: $($known -join ', ')" } }
    $text = [regex]::Replace($text, '(val\s+(\w+)\s*=\s*BuildConfig\.DEBUG\s*&&\s*)(true|false)', {
            param($m)
            $value = if ($on -contains $m.Groups[2].Value) { 'true' } else { 'false' }
            $m.Groups[1].Value + $value
        })
    [IO.File]::WriteAllText($DevFlagsPath, $text, (New-Object Text.UTF8Encoding $false))
}

function Format-Command($o) {
    if ($Builds[$o.Build].NoInstall) { return ".\deploy.ps1 -Build $($o.Build)" }
    $cmd = ".\deploy.ps1 -Target $($o.Target) -Build $($o.Build) -Mode $($o.Mode)"
    if ($null -ne $o.Flags) { $cmd += " -Flags " + $(if ($o.Flags.Count) { $o.Flags -join ',' } else { "''" }) }
    if ($o.Launch) { $cmd += ' -Launch' }
    if ($o.Target -eq 'phone') { $cmd += ' -AllowPhone' }
    return $cmd
}

# ---------- the run ----------

function Invoke-Deploy($o) {
    $b = $Builds[$o.Build]
    $apk = Join-Path $Root $b.Apk

    if ($o.Target -eq 'phone' -and $o.Flags -contains 'AUTO_LOAD_BACKUP') {
        throw 'AUTO_LOAD_BACKUP replaces all sets on every launch. It is refused on the phone.'
    }
    if ($o.Build -ne 'debug' -and $o.Flags) { Write-Warn 'Dev flags are always off outside debug builds; ignoring -Flags.'; $o.Flags = $null }
    $known = @((Get-DevFlags).Keys)
    foreach ($f in @($o.Flags)) { if ($f -and $known -notcontains $f) { throw "Unknown flag $f. Known: $($known -join ', ')" } }

    Write-Host "`n  $(Format-Command $o)" -ForegroundColor DarkGray
    # Read .env before anything else, so a missing password fails fast, even in a dry run.
    $signingArgs = if ($b.Signed) { Get-SigningArgs } else { @() }
    if ($DryRun) { Write-Host '  Dry run: nothing built or installed.'; return }

    # 1. Build first: booting an emulator during a full compile starves this laptop.
    if ($b.Task) {
        $original = $null
        if ($null -ne $o.Flags) {
            $original = [IO.File]::ReadAllBytes($DevFlagsPath)
            Set-DevFlags $o.Flags
            Write-Step "Flags on: $(if ($o.Flags.Count) { $o.Flags -join ', ' } else { 'none' })"
        }
        try {
            Write-Step "Building $($o.Build)"
            Push-Location $Root
            try { & "$Root\gradlew.bat" $b.Task @signingArgs } finally { Pop-Location }
            if ($LASTEXITCODE -ne 0) { throw 'Build failed.' }
        }
        finally {
            if ($original) { [IO.File]::WriteAllBytes($DevFlagsPath, $original); Write-Host '  DevFlags.kt restored.' -ForegroundColor DarkGray }
        }
    }
    if ($b.Out) {
        $built = Join-Path $Root $b.Out
        if (-not (Test-Path $built)) { throw "Build output not found: $built" }
        New-Item -ItemType Directory -Force (Split-Path $apk) | Out-Null
        Copy-Item $built $apk -Force
        $mapping = Join-Path $Root 'app\build\outputs\mapping\release\mapping.txt'
        if (Test-Path $mapping) { Copy-Item $mapping (Join-Path (Split-Path $apk) 'mapping.txt') -Force }
        Write-Host "  Saved $($b.Apk) ($([math]::Round((Get-Item $apk).Length / 1MB, 1)) MB)" -ForegroundColor Green
    }
    if (-not (Test-Path $apk)) { throw "APK not found: $apk" }
    if ($b.NoInstall) { return }

    # 2. Device.
    $serial = Resolve-Serial $o.Target $o.Interactive
    Write-Step "Installing on $($Targets[$o.Target].Label.Trim()) ($serial)"

    if ($o.Mode -eq 'clean') {
        Invoke-Native $Adb @('-s', $serial, 'uninstall', $AppId) | Out-Null
        Write-Host '  Old app and its data removed.'
    }
    $out = (Invoke-Native $Adb @('-s', $serial, 'install', '-r', $apk)) -join "`n"
    if ($out -notmatch 'Success') {
        Write-Host $out
        if ($out -match 'UPDATE_INCOMPATIBLE|signatures do not match') {
            throw 'The installed app is signed with a different key (debug vs release). Export a backup in the app, then use a clean reinstall.'
        }
        throw 'Install failed.'
    }
    Write-Host '  Installed.' -ForegroundColor Green

    if ($o.Flags -contains 'AUTO_LOAD_BACKUP') {
        Write-Warn 'AUTO_LOAD_BACKUP stays on in this install: it reloads the backup on every launch.'
        Write-Warn 'Launch once, then reinstall without it.'
    }

    if ($o.Launch) {
        Invoke-Native $Adb @('-s', $serial, 'shell', 'monkey', '-p', $AppId, '-c', 'android.intent.category.LAUNCHER', '1') | Out-Null
        Write-Host '  Launched.'
    }
}

# ---------- menu ----------

function Read-Choice($title, [string[]]$keys, [string[]]$labels, $default) {
    Write-Host "`n$title" -ForegroundColor White
    for ($i = 0; $i -lt $keys.Count; $i++) {
        $mark = if ($keys[$i] -eq $default) { '*' } else { ' ' }
        Write-Host ("  {0}{1}  {2}" -f ($i + 1), $mark, $labels[$i])
    }
    while ($true) {
        $answer = Read-Host '  Choose (Enter for *, q to quit)'
        if ($answer -eq 'q') { return $null }
        if (-not $answer -and $default) { return $default }
        $n = 0
        if ([int]::TryParse($answer, [ref]$n) -and $n -ge 1 -and $n -le $keys.Count) { return $keys[$n - 1] }
    }
}

function Read-Flags {
    $flags = Get-DevFlags
    $names = @($flags.Keys)
    while ($true) {
        Write-Host "`nDev flags (as in DevFlags.kt; changes apply to this build only)" -ForegroundColor White
        for ($i = 0; $i -lt $names.Count; $i++) {
            $box = if ($flags[$names[$i]]) { '[x]' } else { '[ ]' }
            Write-Host ("  {0,2}  {1} {2}" -f ($i + 1), $box, $names[$i])
        }
        $answer = Read-Host '  Numbers to toggle (e.g. 1 4), Enter to continue'
        if (-not $answer) { break }
        foreach ($part in $answer -split '[\s,]+') {
            $n = 0
            if ([int]::TryParse($part, [ref]$n) -and $n -ge 1 -and $n -le $names.Count) {
                $flags[$names[$n - 1]] = -not $flags[$names[$n - 1]]
            }
        }
    }
    return , @($names | Where-Object { $flags[$_] })
}

function New-QuickRun([string]$preset) {
    [pscustomobject]@{
        Target = 'phone'
        Build = if ($preset -eq 'phone-release') { 'signed' } else { 'debug' }
        Mode = 'update'
        Flags = $null
        Launch = $true
        Interactive = $false
    }
}

function Start-Menu {
    $last = @{ Target = 'emu17'; Build = 'debug'; Mode = 'update' }
    while ($true) {
        Clear-Host
        Write-Host 'Ferrea deploy' -ForegroundColor Cyan
        Show-Status

        Write-Host "`nQuick, on your phone (update, keeps data, no questions)" -ForegroundColor White
        Write-Host '  r  Release'
        Write-Host '  d  Debug'
        $quickKey = Read-Host '  r or d, Enter for the full menu, q to quit'
        if ($quickKey -eq 'q') { return }
        if ($quickKey -in @('r', 'd')) {
            try { Invoke-Deploy (New-QuickRun $(if ($quickKey -eq 'r') { 'phone-release' } else { 'phone-debug' })); Write-Host "`nDone." -ForegroundColor Green }
            catch { Write-Host "`n$($_.Exception.Message)" -ForegroundColor Red }
            if ((Read-Host "`nEnter for the menu, q to quit") -eq 'q') { return }
            continue
        }

        $build = Read-Choice 'Build' @($Builds.Keys) @($Builds.Values | ForEach-Object { $_.Label }) $last.Build
        if (-not $build) { return }

        # The Play bundle is only built, never installed.
        if ($Builds[$build].NoInstall) {
            $o = [pscustomobject]@{ Target = $null; Build = $build; Mode = 'update'; Flags = $null; Launch = $false; Interactive = $true }
            $last.Build = $build
            try { Invoke-Deploy $o; Write-Host "`nDone." -ForegroundColor Green }
            catch { Write-Host "`n$($_.Exception.Message)" -ForegroundColor Red }
            if ((Read-Host "`nEnter for the menu, q to quit") -eq 'q') { return }
            continue
        }

        $target = Read-Choice 'Device' @($Targets.Keys) @($Targets.Values | ForEach-Object { $_.Label }) $last.Target
        if (-not $target) { return }
        if ($target -eq 'phone') {
            if ((Read-Host '  This is your personal phone with real data. Continue? (y/N)') -ne 'y') { continue }
        }

        $flags = $null
        if ($build -eq 'debug') {
            if ((Read-Host "`n  Change dev flags for this build? (y/N)") -eq 'y') { $flags = Read-Flags }
        }

        $mode = Read-Choice 'Install' @('update', 'clean') @('Update        keeps app data', 'Clean         uninstall first, DELETES app data') $last.Mode
        if (-not $mode) { return }
        if ($mode -eq 'clean' -and $target -eq 'phone') {
            Write-Warn 'This deletes every set on your phone. Export a backup in the app first.'
            if ((Read-Host '  Type WIPE to continue') -cne 'WIPE') { continue }
        }

        $launch = (Read-Host "`n  Launch after install? (Y/n)") -ne 'n'

        $o = [pscustomobject]@{ Target = $target; Build = $build; Mode = $mode; Flags = $flags; Launch = $launch; Interactive = $true }
        $last = @{ Target = $target; Build = $build; Mode = 'update' }
        try { Invoke-Deploy $o; Write-Host "`nDone." -ForegroundColor Green }
        catch { Write-Host "`n$($_.Exception.Message)" -ForegroundColor Red }
        if ((Read-Host "`nEnter for the menu, q to quit") -eq 'q') { return }
    }
}

# ---------- entry ----------

if (-not (Test-Path $Adb)) { throw "adb not found at $Adb" }

if ($Status) { Show-Status; return }

if ($Quick) { Invoke-Deploy (New-QuickRun $Quick); return }

if (-not $Target -and -not $Build) { Start-Menu; return }

if (-not $Build) { throw 'Pass -Build (and -Target, except for bundle), or nothing for the menu.' }
if (-not $Target -and -not $Builds[$Build].NoInstall) { throw "-Build $Build needs a -Target." }
if ($Target -eq 'phone' -and -not $AllowPhone) { throw 'Refusing to touch the personal phone without -AllowPhone.' }

# From cmd or powershell -File, "-Flags A,B" arrives as one string.
$flagList = $null
if ($PSBoundParameters.ContainsKey('Flags')) { $flagList = @($Flags | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ }) }

Invoke-Deploy ([pscustomobject]@{ Target = $Target; Build = $Build; Mode = $Mode; Flags = $flagList; Launch = [bool]$Launch; Interactive = $false })
