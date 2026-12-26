# Copies the web app out of the Ferrea repo into its own folder, ready to be a separate (public) git repo.
# Ferrea stays the source of truth: run this after a change, then commit and push inside the target folder.
# Never edit the copy by hand; the next run overwrites it. The target's .git folder is left alone.
#
#   powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\publish-web.ps1
#   powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\publish-web.ps1 -Target D:\somewhere\ferrea-web

param(
    [string]$Target = (Join-Path (Resolve-Path "$PSScriptRoot\..\..\..").Path 'ferrea-web')
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..").Path

if (-not (Test-Path (Join-Path $root 'web\package.json'))) { throw "web\package.json not found under $root" }
New-Item -ItemType Directory -Force -Path $Target | Out-Null

function Mirror($from, $to, [string[]]$skipDirs = @()) {
    # /MIR makes the copy identical (deleting files that no longer exist); robocopy exit codes below 8 are fine.
    $args = @($from, $to, '/MIR', '/NFL', '/NDL', '/NJH', '/NJS', '/NP')
    if ($skipDirs.Count -gt 0) { $args += '/XD'; $args += $skipDirs }
    & robocopy @args | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "robocopy failed for $from (exit code $LASTEXITCODE)" }
}

# The app, without installed packages and build output.
Mirror (Join-Path $root 'web') (Join-Path $Target 'web') @('node_modules', 'dist', 'dev-dist', '.vite')

# The scenarios the web tests read, at the same relative path (../../shared/golden from web/test).
Mirror (Join-Path $root 'shared\golden') (Join-Path $Target 'shared\golden')

# The deploy workflow and the web rules.
New-Item -ItemType Directory -Force -Path (Join-Path $Target '.github\workflows') | Out-Null
Copy-Item (Join-Path $root '.github\workflows\web.yml') (Join-Path $Target '.github\workflows\web.yml') -Force
New-Item -ItemType Directory -Force -Path (Join-Path $Target 'docs') | Out-Null
Copy-Item (Join-Path $root 'docs\web_instructions.md') (Join-Path $Target 'docs\web_instructions.md') -Force

# Files that only make sense in the copy.
@'
node_modules/
dist/
dev-dist/
.vite/
*.tsbuildinfo
'@ | Set-Content -Path (Join-Path $Target '.gitignore') -Encoding utf8

@'
# Ferrea web

A very small Ferrea for a phone browser: Log, History and Backup, with the same progression rules as the Android
app. Add it to the iPhone home screen from Safari; there is no account, no server and no tracking, and everything
is stored on the device.

This repository is generated from the Ferrea project. Do not edit it by hand: changes are overwritten the
next time it is regenerated.

```
cd web
npm install
npm test        # includes the parity tests against the Android engines (shared/golden)
npm run build
```

See `docs/web_instructions.md` for how the rules are kept identical to the Android app.
'@ | Set-Content -Path (Join-Path $Target 'README.md') -Encoding utf8

if (-not (Test-Path (Join-Path $Target '.git'))) {
    git -C $Target init -q
    Write-Host "Created a new git repository in $Target"
}
Write-Host "Web app copied to $Target. Next: review, commit and push there."
