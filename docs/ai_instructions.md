# Ferrea: instructions for AI coding agents

Read this before changing anything. If a request conflicts with this file, say so and propose the closest option that fits.

## 1. What Ferrea is

- A "no-BS" Android gym tracker. Kotlin, Jetpack Compose, Material Design 3, Hilt, Room, DataStore. Code package root: `com.ferrea` (internal). Application ID: `com.liftinglog.tracker`, deliberately brand-neutral and permanent once published.
- One idea: every exercise has a **rep target** (a single number, not a range). Reach it with your heaviest working set at a weight and the **target weight moves up by one step**. Miss it and you stay at that weight. The app shows the next target; the user decides what to lift.
- The job: log sets fast, see the next target, see how you are trending.
- It is NOT a workout planner: no programs, schedules, routines, or start/finish workout buttons. Sessions are detected automatically.
- Built by one developer for his own training. v1 is completely free: no paywall, no ads, no tips (see Tips under Screens and features).
- Non-goals: accounts, social features, gamification (streaks, confetti, rewards for effort), ads, a coaching voice, feature paywalls.
- Name: Ferrea (Italian for "of iron"), replacing the working name Ghisa, which other gym apps use.
- The code uses the Ferrea name too (package `com.ferrea`). One old name is left: the database file `ghisa_database`. Never rename it: the app would open a new, empty database and leave the user's training behind.

## 2. How to work

- Be concise and honest. If an idea fights the philosophy, say so and offer a simpler alternative; do not just comply.
- Keep changes scoped. Do not refactor unrelated code, add dependencies, add settings, or invent features without asking.
- Prefer small phases with a compile-and-test checkpoint. Grep before deleting; list what you found.
- Reuse existing components and helpers (`SegmentedShapes`, `AppModalSheet`, `EmptyStatePlaceholder`, the date formatter, `formatWeight`) before writing new ones.
- At the end of each task report: files touched (one line each), what you verified, and anything you noticed but left alone.
- Keep this file current. When a design decision is made, add it to the section it belongs to, not to a list at the end: one fact in one place, as the rule plus a short reason. Keep history only when it stops someone retrying a bad idea. If code and this file disagree, tell me which is right and update the file.

## 3. Copy and languages

The UI is a neutral utility. Calm, short, factual.

- **Facts, not commands.** Say what happened and what the next target is. Never "you must", "you should", or "great job".
- **Suggest, never block.** The app never prevents the user from lifting or logging anything. "Ferrea suggests, you decide."
- No marketing voice ("Popular choices to help you get started"), no exclamation marks, no emoji anywhere (the Support screen uses Material icons for tiers), no "✓" glyph. Words carry meaning ("Cleared", "Next").
- No jargon in user-facing text: avoid "matrix", "double progression", "overload" in explanations. Categories show as NEW TARGET and SAME TARGET in the UI; `READY_TO_OVERLOAD` and `BUILD_VOLUME` are only internal names. "Volume" in the UI means weight × reps only.
- Sentence case for titles, buttons and rows ("Log set", "Log warm-up", "Exercises library"). UPPERCASE only for the small status labels on cards (labelMedium, Black, letter spacing 1.sp). The exercise selector may also use Black.
- English and Italian. Every new piece of on-screen text goes in both `res/values/strings.xml` and `res/values-it/strings.xml`: full sentences with placeholders, never glued fragments, plurals as `<plurals>` ("1 exercise", "2 exercises"). The tone rules here apply to both languages, and the English quoted in this file is what the English strings say. `LanguageTest` fails when the two files differ in names or placeholders, in every plural form too: Italian shows "other" for ordinary counts ("many" is for millions), and a form asking for a value the code no longer passes crashes the screen.
- Composables use `stringResource`; other app code uses `appString` / `appPlural`. `domain` stays free of Android, so it asks for a sentence with `Words(Phrase.X)` or `Words.count(Count.X, n)`: add the enum entry in `domain/text/Words.kt`, the matching resource (its name in lowercase) and the mapping in `core/locale/ResourcePhrases.kt`. Tests that build sentences call `useEnglishText()`.
- Weights: format with `WorkoutMathEngine.formatWeight` plus `unit.label()` ("80kg × 8"). Prefer "×" in new text; some old text uses "x", so unify when you touch it. Reps-only sets read "12 reps". Never show a weight without its unit.
- Spell units out in accessibility descriptions ("70 kilograms").
- Final periods: supporting text under a title is a sentence and ends with a period (row descriptions, subtitles, empty-state text, dialog bodies, card captions, `ScreenIntro` and `ScreenFooter` lines). Anything that names, labels or confirms has none: titles, buttons, row titles, labels, chips, status labels, tooltips, snackbars and toasts, and the progression lines. Descriptions start with a verb in the third person ("Saves a backup file to your device.").
- Progression text (`toDisplayMessage`, `toChipText` in `ProgressionCategoryMapper`): status labels are uppercase, one per meaning (FIRST SESSION, NEW TARGET, SAME TARGET, GOAL REACHED, AT CEILING). Body lines are short fragments joined by " · " with no final period, and every target says its unit or "reps" ("Target: 82.5kg × 8", "Target: 8 reps (2 remaining)"). Say what a number counts once per line; "×" already means reps, so never write "80kg × 6 reps". Notification chips show the value with its unit ("82.5kg", "15 reps") or a "6/8" count. Card captions (`captionFor`) are the place for full sentences.
- Gym-flavored humor is allowed ONLY on the Support screen. Exception: the muted comparison line on the tonnage screen, kept as a plain fact. It compares with the user's own history ("About 14 times your heaviest month (38,400kg).", `heaviestMonthComparison`, needing 180 days of history and at least 2 times) and falls back to objects ("About 3 blue whales.") before that.
- Progression wording: user-facing text avoids "baseline": a heavier set that missed reads "Heavier weight kept", a first session reads "Target: any weight × 10" (reps-only: "as many as you can"). After a cleared target, reps logged at the next weight show as "(5 remaining)", matching the notification's "3/8". Fewer reps than last session at the same weight says how many ("2 reps short of last session · Target: 80kg × 8").
- Language setting: System (the default), English or Italian; a phone in any other language gets English.
  - It is stored by Android through AppCompat's per-app language, not in `AppSettings`, so it also appears in the system's app settings.
  - Language changes words only, month and day names included. Date order, 12/24-hour clock, default weight unit and decimal separator keep following the phone (`AppLocale.phone`, while words use `AppLocale.text`), and explicit choices are never touched.
  - Exercise names, exports and backups stay English. The web app is Italian only, with this app's Italian wording. `ScoreDetailsSheet` stays English too (developer only).
  - Choosing a language in Settings goes through `LanguageFade` (fade out, activity rebuild, fade in, window painted with the app background), because the bare rebuild blinked.

## 4. Glossary

- **Target reps**: the rep count to reach at a weight (per exercise).
- **Working set**: any set that is not flagged as a warm-up.
- **Top set**: the heaviest working set of a session. It alone decides progression.
- **Back-off set**: a lighter set after the top set. Ignored by progression.
- **Step / step scale**: the weight increase between targets. Each exercise has a base step per unit system and optional tiers ("2 up to 20, then 5").
- **Session**: consecutive sets (any exercise) with gaps shorter than 4 hours (`EngineDefaults.SESSION_THRESHOLD_MS`). A session belongs to the calendar day on which it started. The gap is fixed; no setting.
- **Planned sets**: optional per-exercise reminder of how many sets the user intends to do. Informational only: they never change targets or progression.
- **Reps-only exercise**: no weight (captain's chair, etc.). Single-number engine (`SingleMetricEngine`).
- **Timed exercise**: a hold (plank, dead hang). No weight and no reps; the number that counts is the seconds, kept in its own column. Same engine as reps-only, counting seconds.
- **Display unit**: kg or lb as chosen by the user.

## 5. Progression engine (as designed)

Lives in `domain/progression`. Pure Kotlin, stateless: everything is derived from logged sets on every call.

- Sets are grouped into sessions per exercise (`groupIntoSessions`; it expects input sorted NEWEST FIRST).
- The reference is the last completed session. Its top set (heaviest weight, ties by reps, among sets with reps at or above max(target/2, quality floor)) decides readiness.
- Cleared = the top set reached the target reps. Next weight = `stepScale.next(weight)`.
- Categories: `READY_TO_OVERLOAD` (last session cleared, new session), `GOAL_REACHED` (target cleared today), `BUILD_VOLUME` (otherwise), `OTHER` (no sets).
- **Goals are cyclical**: clearing the next weight in the same session produces a new next target. Never tell the user to go heavier now or later; the card shows CLEARED and NEXT as facts, and a helper caption explains the state (e.g. "Target cleared. Advance, repeat, or back-off." or "Progression unlocked for next session.").
- **Ratchet**: the baseline follows the heaviest qualifying set of the last session. It also applies within today's session: a set heavier than the target with enough reps to qualify (at least max(target/2, quality floor)) becomes today's target at once, so today and next session agree. With fewer reps than last session it reads "Heavier weight kept · Target: 65kg × 10"; with as many or more, "Best: 65kg × 8 · Target: 10 reps (2 remaining)". A heavier set with too few reps to qualify changes nothing. Because the target moves at once, a light "finisher" session under 25% lighter still counts as the reference, but the next heavier set corrects the target.
- **Lighter sessions**: a session at least 25% lighter than the last normal session, within 14 days of it, is not used as the reference (`EngineDefaults`). The target stays, the header still shows the real last session, and the card says "Last session was lighter, so the target stays." (the status card under By exercise says "Last session was lighter."; the notification leaves it out, to stay short: `toDisplayMessage(includeLighterNote = false)`) Past 14 days the drop counts as real. Mild deloads under 25% are not detected.
- **Max-test sessions**: a finished session with no working set (every set under the rep floor) whose heaviest set is above the last session that had one, such as a day of heavy singles, is not used as the reference, the lighter-session check or the plateau count. A bad day at or below that weight still counts and keeps the target. A first-ever session has nothing to compare with and is used as is. Weight comparisons in the engine use `WEIGHT_EPSILON`.
- **Held drop**: the first session to go to a lower weight that also missed the target is not used as the reference (`countHeldDrop`), so one rough day, such as a single 35kg × 6 after 40kg × 12, keeps the target (45kg) and shows the same "Last session was lighter" note. A second session at the lower weight (equal to or lower than the first) makes the drop real. Not held: a lower weight that cleared its target, or one logged more than 14 days after the session before it (a return from a break). Like the lighter-session skip, the held session leaves the plateau count. The web port has the same rule.
- **Lighter sets are ignored** by progression. Warm-ups are an explicit flag, never auto-detected, and are excluded before the engine, at the ViewModel boundary, never inside the engines.
- **Back-off suggestion**: before the first working set the card shows LIGHTER | TARGET | HEAVIER (equal-effort alternatives for busy gyms). After at least one working set it shows BACK-OFF | TARGET at the target reps.
  - Back-off is effort-based (`BackOff`): the weight the latest working set implies at the target reps through the 1RM formula, times 90%, rounded down to the step ladder, and at least two steps below that set (`EngineDefaults.BACK_OFF_MIN_STEPS`). Example: 65kg × 7 at a 10-rep target gives 52.5kg with 2.5kg steps.
  - The 90% is the Standard of a three-choice setting, "Back-off weight" (`BackOffLevel`: Lighter 85%, Standard 90%, Heavier 95%), in the Advanced group. One setting was added because the right drop depends on how the lifter trains (a drop-set style wants more, a back-off-volume style less) and the developer needed both ends over time; a free percentage was rejected, since it invites 100%. Rounding down stays fixed. The two-step minimum holds for Lighter and Standard, but Heavier needs only one step (`BackOffLevel.minSteps`, `BACK_OFF_MIN_STEPS_HEAVIER`): with two, Heavier matched Standard on about half of the developer's lifts (cable stacks, 5kg jumps), where the minimum already decided the weight. The effort-based ideal still takes it further after a hard set. Display only. The web app has no settings screen and stays on Standard (`FIXED_SETTINGS`); the golden fixtures use the default, so they did not change.
  - It follows the latest working set, not the session's top set, so further back-off sets keep stepping down, like a drop set; it accounts for that set's reps, and one step after a hard set is not a real back-off.
  - While every set of the session is below 60% of the target weight (`EngineDefaults.BACK_OFF_MIN_WEIGHT_FRACTION`), no back-off is shown: such a set is almost surely an unflagged warm-up. Display only; never changes progression.
- **Reps-only mode** (explicit per-exercise setting): the target follows the weight rule.
  - It starts at the first session's best plus 1; a session that reaches it raises it to that session's best plus 1, and a session that misses it leaves it where it was (SAME TARGET, `MetricReason.Target(held = true)`).
  - After 3 finished sessions in a row below the target (`EngineDefaults.REBASE_AFTER_MISSED_SESSIONS`) it rebases to the best of those sessions plus 1 (a NEW TARGET), so a lasting drop (an injury, a long break) becomes the baseline like a lower weight does; one or two bad days change nothing.
  - Ceiling default 20. It is worked out by walking the sessions oldest first, so nothing is stored.
  - The plateau count (`staleSessionsCount`, "sessions without progress") is the number of finished sessions in a row that missed the target of their time; a rebase does not restart it, only reaching a target ends it, so a lasting stall reaches the plateau threshold like a weight lift does. The same applies to timed exercises.
  - Example: a record of 23 sets a target of 24, and an 18 leaves it at 24, shown as SAME TARGET. This also makes "N left to 24 reps" in the Stats lists a real count.
- **Timed mode** (third per-exercise mode): the same rule on seconds, `durationSeconds` on the set: the target rises by 5 seconds over the longest hold when a session reaches it and stays when it misses, ceiling default 120 s (`EngineDefaults.TIMED_STEP_SECONDS`, `DEFAULT_DURATION_CEILING_SECONDS`). `SingleMetricEngine` takes a `MetricUnit`; in its `ProgressionState` the "reps" fields hold seconds for a timed exercise. A timed set stores 0 in `reps` and `weight`. Volume, tonnage and 1RM skip timed and reps-only exercises. Durations read "45s", "1m 05s" (`formatDuration`), spelled out for screen readers. It has its own columns (`ExerciseSet.durationSeconds`, `Exercise.durationCeilingSeconds`, Room 7 to 8) rather than being reps with a different label. Four defaults ship: Bodyweight Plank, Side Plank, Dead Hang, Wall Sit (ids `plank`, `side_plank`, `dead_hang`, `wall_sit`). Left out so far: a live stopwatch, weighted holds, importing timed rows from other apps, and the green "cleared" colouring of timed rows in the Log history.
- **A changed rep target never rewrites the past**: anything that looks back (the plateau count, History's cleared star, the consistency grid, the By exercise graph's marks and diamonds, the working-set floor that picks a past session's top set, the max-test and held-drop checks, Best recent, the Sessions count, the trend and strength curve) judges a session with the target saved on its newest set (`targetRepsWhenLogged`), a set with its own (`targetRepsAtLog`), falling back to the current one; what to lift next, and whether the reference session cleared, always use the current target. Judging old sessions by today's target turned months of cleared sessions into a plateau after raising it, and old 6-rep working sets into low-rep diamonds. The web port does the same for the count, the floor and the held drop.
- Engines must not call `System.currentTimeMillis()` for logic; use the `relativeTime` parameter.
- Engine constants live in `EngineDefaults`.

## 6. Data, storage and privacy

### Units and records

- Weights are stored in **kg** (Float) always. Convert once, at the display boundary: `UnitSystem.fromKg` (rounds to 2 decimals) and `toKg` (exact 0.45359237, no rounding on save).
- Engines are unit-agnostic. The ViewModel feeds them sets and steps already converted to the display unit, so their output (`ProgressionState`) is in the display unit. Never convert it a second time.
- **Steps are equipment configuration and are never converted**: `weightStepKg` and `weightStepLb`, with optional `stepTiersKg` / `stepTiersLb` (tiers: step up uses `from <= w`, step down uses `from < w`).
- Compare float weights with a small epsilon.
- Timestamps are epoch millis. Never store formatted strings. Format with the app date formatter (`LocalAppDateFormatter` / `AppDateFormatter`); never use `SimpleDateFormat`.
- `ExerciseSet` snapshots the context at log time: `targetRepsAtLog`, `stepKgAtLog`, `stepLbAtLog`, `plannedSetsAtLog`, `createdAt`, `updatedAt`, `isWarmup`, `note`. NULL means unknown. Edits change only the edited fields and `updatedAt`, never the snapshots.
- `Exercise`: category, equipment, preferred target reps, per-unit steps and tiers, `progressionMode` (WEIGHT_REPS, REPS_ONLY or TIMED), `repsCeiling`, `durationCeilingSeconds`, `plannedSets`, archived flag.
- Decimal input accepts both "." and "," (`parseDecimalInput`). Never silently fall back to an old value on a parse failure.
- Schema changes to `@Entity` classes (`Exercise`, `ExerciseSet`) require an explicit Room `Migration` in `data/local/database` and a database version bump.

### Persistence, backup and export

- Room: explicit migrations only, `exportSchema = true` with schemas committed, no destructive fallback in release builds. Never edit a shipped migration. Keep existing column names when renaming Kotlin properties.
- DataStore keys are never renamed or reused for another meaning; new keys always have defaults.
- Automatic backup: writes `ferrea_auto_backup_yyyy_MM_dd.json` (same format as the manual export) into a folder the user picked with the system folder picker (a persisted tree URI, no storage permission), when the app leaves the foreground and the chosen interval (off, 1, 3, 5 or 7 calendar days) has passed. No background job and no new dependency: data only changes while the app is open. One file per day, the newest 7 are kept. Its state (interval, folder, last backup, failed flag) lives in `AppState`, because the Backup screen owns it.
- Strong CSV import adds sets and never replaces: exercise names match only when they use the same words ("Bench Press (Barbell)" is "Barbell Bench Press"), otherwise a new exercise is created in Ferrea's naming (equipment first); assisted, timed and distance rows are skipped and counted; the file's weight unit is asked, not guessed; sets already present (same exercise, time, reps, weight) are skipped, so a second import adds nothing.
- Backup/export: kg always, wrapper object with `formatVersion`, tolerant import (missing keys use defaults, unknown newer versions are refused with a message, unknown keys ignored). Additive optional keys do not need a version bump. Settings and app state are not exported.
- JSON exports (History day export, Stats summary export) must stay display-format independent: ISO dates, plain numbers, no locale formatting. Weights are in the display unit, named by a `weight_unit` field.
- The Stats summary export (`domain/stats/StatsSummaryBuilder`, pure and tested; `feature/trend/StatsExport` writes the JSON) has `format_version`. Add fields freely; renaming or removing one needs a version bump. The top of the file is a guide for an AI reader (`domain/stats/StatsExportGuide`: `how_ferrea_works`, `rules`, `settings`, `field_guide`); its numbers come from the engine constants and it must be updated when a rule or a field changes.
- Deletes are by explicit set ids, scoped to the session; undo re-inserts the exact rows.
- Notifications: Android 16 Live Update builder with a legacy fallback; foreground service type `specialUse`; check POST_NOTIFICATIONS.

### Default exercises and privacy

- Default exercises target a broad audience: 3 planned sets, and 8, 10, 12 or 15 reps by type. Names go equipment, variation, movement. Assisted machines are left out, because more assistance is easier and the engine treats heavier as harder.
- The app makes no network requests and says so in the privacy policy. The Play Billing library adds `INTERNET`, `ACCESS_NETWORK_STATE` and `com.android.vending.BILLING` to the merged manifest, so `AndroidManifest.xml` removes all three with `tools:node="remove"`, and `BillingManager` builds its client lazily, only when tips are on. Anything new must not add network use without updating the policy. When tips return, delete those three lines and update the policy.
- Demo build (`demo` build type, "Ferrea demo", application ID ending in `.demo`): the release app with an invented history, for a reviewer and for the README screenshots.
  - `scripts/make_demo_history.py` writes `app/src/demo/assets/demo_history.json`, never from real data. It loads once, before the welcome sheet is first closed, in kg because the history is in round kilograms.
  - `endingTheDayBefore` moves it so the last session was yesterday: a fixed history would leave the New and Same target cards empty after 90 days.
  - There is no "load sample data" button in the real app, because it would mix invented sets with a user's own.

## 7. UI standards

- Material 3 by default: M3 components, color roles, typography and shapes. Deviate only when there is a reason, and note it in a comment.
- Cards and rows sit on `surfaceContainerHigh`. Plain list rows use `SegmentedRowSurface` and `SegmentedRowContent`. Lists use `SegmentedShapes.segmentedShape(...)`: 4dp inner corners, 16dp outer, 2dp between rows. 16dp horizontal screen padding, 16dp between blocks, 32dp between sections.
- Hierarchy: inputs > current target > history. Past data uses muted text and regular weight. One accent role per meaning: the primary color marks the target and the main action, not decoration.
- Secondary screens use `FullscreenScaffold`. Section headers use `SectionHeader` (titleSmall, primary) everywhere, including Stats. Spacing around sections is one rule: 32dp from the last row of a section to the next title, 8dp from a title to its first row, 16dp under the top bar for whatever opens the screen (`SectionHeader(isFirst = true)` when that is a title), and 16dp plus the gesture inset after the last row. Lists space their rows by `AppSpacing.RowGap`, and `SectionHeader` subtracts that from its own padding, so never add a manual spacer next to a title. The one exception is the sticky category headers of the exercise library and picker (`ExerciseGroupHeader`): compact, 12dp above and below, because they pin on an opaque surface. Simple screens open with `ScreenIntro` (title and one muted line, no icon). What a screen explains about itself goes last, in `ScreenFooter`: an info icon and muted paragraphs on the plain background, as in Android's settings. It answers "why is this number or list like this?" (Typical lift, New and Same target); text needed before acting stays in `ScreenIntro`. It brings its own 16dp gap. The same look next to a control is `InfoText` (the mode help in the exercise form). A card is one object, segmented rows are things to tap, plain text is only read.
- Menus use `AppDropdownMenu` (actions) and `AppChoiceMenu` (pick one value, current one checked) from `core/ui/components`: the Material 3 expressive menu (`DropdownMenuPopup`, `DropdownMenuGroup`).
  - Material 3 is on `1.5.0-rc01` by decision; move to 1.5.0 final when it ships.
  - The library's expressive and new APIs are called only inside small wrappers in `core/ui/components`, so a later API change is one edit: `AppDropdownMenu` and `AppChoiceMenu` (the menu API), `AppSegmentedControl` (connected button group, for every single-choice control of two or three options), `AppLoadingIndicator` (every loading state), `AppPrimaryButton` (the full-width action of a sheet), `AppSlider` (the `SliderState` slider) and `rememberAppSheetState` (never the deprecated `rememberModalBottomSheetState`).
  - `AppTheme` wraps the app in `MaterialExpressiveTheme` with the expressive motion scheme, which only changes the motion of the library's own components; colors, type and shapes stay the app's own, and our `AppMotion` tweens stay.
  - Other expressive components (navigation bar, top bar, FAB menu, floating toolbar, wavy progress) are not adopted without asking. The Log button stays a plain shape: its press morph was tried and rejected.
- Bottom sheets use `AppModalSheet` (title, content, optional action area). Standard anatomy: full-width primary action (`AppPrimaryButton`, 56dp), text button for the secondary one, destructive in the error color. Exceptions: list pickers and pager sheets.
- Destructive actions are immediate with an **Undo snackbar**, not confirmation dialogs. Exceptions: permanently deleting an exercise and its history, which cannot be undone, and resetting advanced settings.
- Top bars read the real scroll position: pass `scrollState` to `FullscreenScaffold`, or use `rememberIsScrolled` with `rememberTopBarColor`. No `TopAppBarScrollBehavior`.
- Ripples follow the pressed shape. Put `clip(shape)` before `clickable`, or use `Surface(onClick)` when there is a shadow. Rows that blend into a padded sheet get a rounded ripple.
- Long lists use `ListScrollbar` (`core/ui/components`), a fast-scroll thumb that fades out. Its position is counted in rows, not pixels: a lazy list only knows the height of rows it has drawn, and a pixel position built from a running average jumped whenever a taller or shorter row first appeared, and disagreed with the list while dragging. In rows the thumb and the drag use one measure, so nothing snaps on release; the cost is a thumb that moves a little faster over tall rows. The thumb has a fixed size, because a size that follows the visible rows would flicker. A short screen with one very tall block (the strength screen) scrolls a plain Column instead and passes its `ScrollState`, which is exact in pixels; counted in rows the thumb would crawl through the block and jump at its edges.
- List items with stable keys use `animateItem()`, so they fade in when they return.
- Empty states use `EmptyStatePlaceholder`. Generous whitespace is intentional. Do not add suggestions for first-time users.
- No expand/collapse tables. Sets are shown as chips; tapping a chip opens ONE edit sheet. No stacked or paged modals.
- Warm-up UI: a flame toggle next to the exercise name on every exercise; the log button reads "Log warm-up" while it is on. Colors come from `warmupColors()`: orange, shifted away only when the theme is orange too. On Log and in the last session sheet only working sets are numbered (`workingSetNumbers`), so "Set 1" is the first of the planned sets, as on the plan bar; History's edit sheet counts every set by position, because a warm-up is edited there too.
- Logging screen: info at the top (target card), controls anchored at the bottom (timer strip, exercise selector, reps and weight steppers, full-width Log button). The primary action is always one tap away.
- Active session notifications: logging sets updates the active session notification and status-bar Live Update chip via `WorkoutNotificationController`. The notification line is the progression line without the lighter-session note, because it has to fit on one or two lines.
- Dates and "today": a screen or ViewModel that reads the clock once keeps yesterday after midnight. Screens that show the current day use `rememberCurrentDay()` (`core/ui/utils/CurrentDay`), which re-reads it when the screen resumes and at midnight; History keeps its own `todayMillis` in `HistoryViewModel` with `refreshToday()`, and whoever was on the old today follows to the new one.
- Accessibility & Haptics: Group complex UI rows via `semantics(mergeDescendants = true)`. Accommodate 200% font scaling via flexible height or `TextAutoSize`. Provide semantic haptics (`TextHandleMove` for steppers, `LongPress` for goal reached/log confirmation) but do not overuse.
- Edge-to-edge: The app draws behind system bars. Enforce `enableEdgeToEdge()` in MainActivity. Use `WindowInsets` padding properly for FABs and bottom bars so they don't clip under navigation pills.
- Process Death: Use `rememberSaveable` (for UI transient state) and `SavedStateHandle` (for ViewModels) over simple `remember` or `MutableStateFlow` to ensure selections survive background OS kills.
- Every icon button has a content description; touch targets are at least 48dp; sheets, charts and live timers need sensible semantics (no per-second announcements); Compose follows the system animation setting on its own (tested on a Pixel), so no reduce-motion checks are needed. Check light and dark theme and 200% font scale.
- `LocalAppDateFormatter` is the app-wide CompositionLocal for dates. Do not add more CompositionLocals for data; pass explicit parameters.

## 8. Settings and defaults: where things go

Settings are the last resort. A new setting needs (1) a user preference, not an engine tuning knob, (2) an effect visible within one session, and (3) no sensible default for everyone. Otherwise use a constant.

| What it is | Where it goes |
|---|---|
| Engine behavior constant | `EngineDefaults` (named, with KDoc) |
| A real user preference | `AppSettings` field with a default, `SettingsStore` key (never rename keys), range in `SettingsLimits`, and one entry in the settings catalog |
| One-time flag or internal bookkeeping (onboarding, hints, last seeded version, isSupporter) | `AppStateStore` and `AppState` |
| Per-exercise configuration | nullable `Exercise` column + Room migration + optional import/export key + editor field |
| Context at log time | snapshot column on `ExerciseSet` |
| Defaults for bundled exercises | `default_exercises.json` (bump `seedVersion`; insert missing ids only, never overwrite user edits; ids stay stable) |
| UI sizes, spacing, durations | shared constants next to the component (e.g. sheet defaults); no scattered magic numbers. Shared ones live in `core/designsystem`: `AppSpacing` (2, 4, 8, 12, 16, 24, 32), `ScreenPadding` (list bottom, FAB clearance, placeholder), `AppSizes` (48dp touch target, icon sizes 16, 18, 20, 24), `AppTextSizes`, `AppAlpha`, and the theme's `AppShapes` (4, 8, 12, 16, 24); motion in `AppMotion`; time in `domain/TimeUnits` |
| Progression and card text | `ProgressionCategoryMapper` |

Current settings: language, theme, theme colors, weight unit (kg/lb), date format, time format, active-session notification, and a short Advanced group (1RM formula, plateau threshold, graph depth, suggested exercise limit, alternatives range, back-off weight). The 1RM formula changes displayed estimates and the back-off suggestion, never targets; the back-off weight changes only the back-off suggestion. Reset advanced settings covers all of them.

Settings rows: a choice with explanation blocks (1RM formula, back-off weight) opens its detail sheet, which is where the explanation lives; a choice without them is a dropdown menu. Both show their value in the primary color, so the two kinds of row read alike.

## 9. Screens and features

### Log, History and notification

- Log is for training now (targets, suggestions, rest timer, notification); History edits the record and never shows targets, suggestions or the timer. The Log screen has no date control.
- Adding sets in History: every exercise card, today included, ends with an outlined "+" chip that copies that card's last working set one minute later, never later than now.
  - New exercises go through the FAB on past days with sets, or "Add set" on empty past days; today's new exercises start on Log.
  - The add sheet reuses the edit sheet with a time row (default one minute after the day's last set, or noon); the time picker is a dialog, the one accepted modal on top of a sheet.
  - When the exercise already has sets that day, the sheet also shows them as time chips with a plus between and around them: position first, the time follows (`SetPlacement`: the middle of the neighbours, a tie nudged by seconds, never in the future).
  - The time row says when the time starts a new session or joins two. Existing sets never change time; to move one, delete it and add it again.
- Both export sheets (History's day and Stats' summary) are one `JsonExportSheet`, which opens with a muted description of what the file holds (a required parameter, so a new export cannot skip it).
- "Jump to today" is a top bar icon shown off today, so the bottom of History holds only the FAB.
- The notification stays short: it never carries the lighter-session note (the Log card caption does).

### Stats: Overview and lists

- The third tab is Stats, with Overview and By exercise inside it. Code keeps the `trend` names.
- New targets and Same target (the Overview cards, their lists, and the export's two counts and stalled list) cover only exercises that are not archived, were logged in the last 90 days (`RECENT_WINDOW_DAYS`) and are past their first session (`isListedInProgress`). An exercise dropped months ago is not a current target.
- Each of the two cards has a third line with its share of those exercises ("19% of 21", `targetShares`), so months with a different number of exercises compare. The second percentage is the remainder of the first, and there is no line with no exercises. It uses the cards' own set of exercises: a separate idea of "main" lifts would make the number and its share count different things.
- Plateaued exercises (as many sessions without progress as the plateau setting) are listed first in the Same target list, under a "Plateau · 3" title (how many there are) with their session count, and the rest follow under "Other exercises"; with none there are no titles. Filter chips were considered and left out while Plateau is the only slice. There is no separate Overview card and no sheet behind the Plateau card on By exercise: an unused one that listed those sessions was deleted.
- The consistency grid opens on the twelve weeks up to today and "Now" returns there. Paging jumps over empty stretches, so a long break cannot block it, and the weekly pace counts only weeks since the first workout (`ConsistencyWindow`).
- One definition of a personal record (`PersonalRecords`, used by the Stats cards and the export): a heavier weight, more reps at the heaviest weight so far, or a higher estimated 1RM. Reps-only: more reps. A tie never counts, so a record keeps its first date.

### Stats: By exercise

- The status card under By exercise (`toStatusCard`) has the status as its small title (sentence case: New target, Same target, Next target, First session, At ceiling), the target as the big value, and at most one line: reps still to go, cleared today, any weight, or a lighter last session. It replaced a "Category" card that carried the whole progression line, too long in Italian.
- "Days since last PR" shows "-" and "Counts from your second session." during an exercise's first session, because every first set is a record with nothing to beat.
- "Best recent" on By exercise means the last 90 days in every mode. With nothing recent the card shows the top of the last session that had a working set, titled "Last best weight" (or reps, or time) with its date, instead of "0 reps". A history without weight shows no Est. 1RM card.
- By exercise graph points follow History: the whole session decides whether a target was cleared, and the point carries the day the session started. Its dates (axis ends and tooltip) carry the year when it is not the current one, as on the strength curve. `ExerciseProgressionCalculator` converts weights to the display unit once.
- The graph spaces sessions evenly, not by date, so it carries a few faint month marks (`sessionMonthMarks`: at most 4, every month or every third, sixth or twelfth as the history grows, a January reads as its year, labelled under the plot where the label fits) and the line is dashed on the segments that touch a diamond, so a point of another kind does not read as a normal step.
- A "Sessions" card (last on By exercise, with "Since <date> · N sets", the sets inside the counted sessions; total reps were left out as a number nobody acts on) counts the sessions of the exercise that have at least one working set (`countWorkingSessions`: reps at or above the floor, judged with the target the sets were logged with; reps-only and timed count every session). A day of heavy singles is a logged session but not a session of the exercise. The export's per-exercise `total_sessions`, average sets and sessions per week use the same count; the overview's total counts any session.
- Heavy singles and other low-rep sets (fewer reps than a working set needs, the same floor progression uses) never move targets. On the By exercise graph the Max weight line follows working sets only, so a heavy single does not turn the next working session into a drop. The single is a hollow diamond beside the line instead: above the session's point on a day that also had working sets, or alone, with the line going past it, on a day of only singles (a session with no working set keeps its place on the axis). The axis stretches to reach it, and the tooltip names the heavier single. A 1RM point built from such a set is drawn as a diamond on the line (filled when the target was cleared), and the legend gains "Low-rep set" when any mark is one. The 1RM line, records and "All-time max" still count every set.

### Stats: strength curve

- Strength curve (Stats > Overview, first on the screen under a "Typical lift" section header), `StrengthCurveEngine`: how estimated strength moved since the first counted set.
  - Per lift and session, the best estimated 1RM from the sets `TrendEngine.isUsable` counts, in logarithms; all lifts are fitted at once as the lift's own level plus the week's level, and the week levels are the curve, so adding or swapping lifts does not move it and no weights are added together. Sessions far from the fit count less (Huber, spread never under 3%), neighbouring weeks are linked (`STRENGTH_SMOOTHING` = 1, weaker across gaps).
  - Only finished Monday-to-Sunday weeks are plotted, because a one-workout week swung the end by up to 5 points. A lift needs 3 sessions over 14 days; the curve is hidden under 8 weeks or 3 lifts, and a line of text holds its place ("Appears after 8 weeks of sets with at least 3 lifts."). Zero is the average of the first 3 weeks, and All draws those weeks as one starting point at 0% (`StrengthCurve.weeksIn`): drawn one by one the first sat at -6% on real history and the line began below zero. Zero at week 1 alone was rejected, because it counted the weeks spent finding weights as gain (+41% against +33%). The stored weeks, the other ranges and the lift rows are unchanged.
  - The date row has faint vertical marks anchored to the calendar (`dateTicks`: every second Monday up to about four months, then the first of each month, thinned to quarters and then years for long histories; January reads as its year, "2024"), each kept only if its label fits between the first and last date. Januaries take their room first, and from a year of history the first date is a month and year: before that, a four-year chart showed no year at all.
  - Dates in the text around the curve carry their year when it is not the current one (`dateShortOrLong`).
  - The vertical axis aims for five steps and allows 25% (`strengthAxisBounds`), so a dip just under zero does not leave an empty 50% below it.
  - Weeks 3 or more apart are joined by a dashed line with no label on the card, its two edges marked by dashed vertical lines; the screen behind it gives the dates when nothing was logged, and so does the chart's screen reader description.
  - The curve restarts only at a change of program: fewer than 3 lifts logged on both sides while at least 3 carry on afterwards for two weeks or more. A thin week cuts nothing (an earlier rule hid the whole card after a week with only two familiar lifts).
  - It is not part of the Stats export.
- The strength card opens with the percentage and "weight for the same reps" beside it, because a bare strength percentage said nothing: with Epley, a change in estimated 1RM is the same change in weight at the same reps.
  - Chips under the chart (`ChartChips`, as on By exercise) pick All, 6 months or 8 weeks; All is the default, and the choice is shared with the screen behind (`StrengthRangeHolder`, not kept across restarts). A range is the same line seen from a later start, counted from its first week, so the number is always where the visible line ends.
  - The number is colored by its sign: primary up, error down, onSurface at 0% (chosen over a plain number although a negative one is rare: not everyone's training only rises), and it cross-fades when it changes. A pill in the old trend banner's container colors was built and dropped as cluttered; a counting animation was left out because it reads like a reward. In the Neutral theme primary is close to onSurface, so mostly only a drop shows color.
  - A shorter chip appears only when it leaves something out and still has 5 weeks of counted sessions; with only All there are no chips.
  - Tapping the card opens a full screen. In order:
    - the picked range's number and an example ("For the same reps, 50kg then is about 63kg now.", 100lb in pounds), then the chart and chips;
    - each lift's best set in its own first 3 calendar weeks (counted from the week it first appears in the picked range) and in the range's latest 3 (2 at each end in a short range, so they never overlap; a lift too new for the two to be apart, or not logged in the latest weeks, has no row), as exercise rows that open it under By exercise, largest rise first;
    - the "Lifts" section: the count is in its title ("Lifts · 18 of 19 up", like "Plateau · 3"), and the rows are plain segmented rows, as in every other list. With nothing to compare the title is "Lifts" and one sentence takes the rows' place;
    - a `ScreenFooter`: what a session counts as, what a row compares and why it can differ from the number at the top, the breaks (3 weeks or more with no sets at all; the latest two named, older ones counted), and how many lifts have no row and why. A sheet naming those lifts is built (`UncomparedLiftsSheet`) but not reachable: one level too many;
    - loose sentences between or under the rows were tried first and read as one long list with them; one card around the rows and a second around the notes hid where a row starts and ends. So text about the list goes in its title or in the footer.
  - On that screen the axis labels fade as on By exercise and the rows cross-fade as one block when the range or order changes (the Tonnage ranking and New/Same target lists fade out, swap and fade in when their sort flips: `rememberFadeSwap`). The top bar sort icon of the other Stats lists reverses the order, and the arrow between the two sets is an inline icon because the font's arrow sits low.
  - Rows used to compare every lift with the range's first weeks, which left out lifts first logged a little later (a bench started on day 20 of 21); each now runs from its own start, so row percentages cover different spans. Accepted limits: the first weeks, spent finding weights, stay inside the All number (on real history, starting three weeks later read +19% against +34%); a shorter range says nothing of what came before it; replacing nearly every exercise restarts the curve.
- Rejected on the way to the strength card: a fixed six-month window (sliding past a break it took its zero from the comeback; on real history +10% to +23% in two weeks with no change in training), a rule reaching back past breaks (built, then dropped with the window), a status word for each range (over long ranges it only restated the number), the overall trend banner beside the card (on real history, whenever it read progress the 8-week number was positive too), compounding the trend's weekly rate (it missed the drop across a break: +73% against +24% direct) and chaining week-to-week changes (drifted to +44%).
  - Simulated 10-year histories (December 2026): All stayed within about 5% of the truth in weight terms with up to two exercise swaps a quarter (6.5% with four), 100 fitting rounds matched 3000 within 0.05%, and a build took 0.3 s at 10 years and 0.9 s at 20 on the laptop.

### Stats: overall trend, export and 1RM

- Overall trend, `TrendEngine` in `domain/progression`, pure and stateless: for each lift, the best estimated 1RM of each session over the last 56 days (sets with a weight and the exercise's own working-set floor, half its target reps and never fewer than 3, up to 15 reps; `TrendEngine.isUsable`, fed the exercises' target reps), a Theil-Sen trend line through them (the median slope over every pair of sessions, so one odd session cannot tilt it), as a change per week.
  - A lift counts with at least 3 sessions over 14 days or more and a session in the last 21 days; its rate is capped at ±8% a week and it weighs as many sessions as it has (up to 8). The trend is the weighted median of the lifts' rates, and needs at least 3 lifts.
  - The ladder is in percent per week (`EngineDefaults.TREND_*`): Decreasing at -1.0 or lower, Slight decrease at -0.3, Stable in between, Increasing at +0.3, Strong progress at +1.5, Large increase at +4.0. "Resting" (nothing logged in 7 days) overrides it.
  - A break needs no special case: old sessions leave the window and the return reads as the rise it is.
  - An earlier method (one recent week against an average of the weeks before, `AdaptationEngine`) was replaced and deleted: it set one session against an average of about five, so its labels flipped on session noise, it spoke from a single lift, and it counted heavy singles.
  - `BannerReplayTest` replays it over `app/src/debug/assets/ferrea_backup.json` into `app/build/banner_replay.txt` when the environment variable `BANNER_REPLAY` is set; use it to tune thresholds against real history.
  - It was the banner on Stats > Overview until the strength card replaced it. `analyze` is now read only by the score details sheet and the replay, timing and unit tests; its set filter and session points feed the strength curve, and its trend line the Stats export.
- Personal score details: `AppFeatures.SCORE_DETAILS_ENABLED` (a plain true or false in the file, off since the banner left Stats) shows a small floating icon on Stats > Overview that opens `ScoreDetailsSheet`, the numbers behind the overall trend (window, each lift's sessions and rate, the cap, the weighted median and the ladder). It reads `TrendEngine.analyze`. It is for the developer's own use.
- Stats has a share icon (same as History's) that exports a summary JSON for personal use or an AI: overview totals and consistency, per-exercise engine state (target, status, plateau, est. 1RM change over 4 and 12 weeks, records), weekly tonnage for 12 weeks, sets per muscle group per week, and stalled exercises. It opens with a short "how Ferrea works" note. Raw sets stay in the backup, and the export gives no advice. It replaced the hidden owner-only overview export.
- The export's `est_1rm_change_pct_4_weeks` and `_12_weeks` use the overall trend's line (`TrendEngine.fittedChange`, the same usable sets), not a difference between two sessions; they are null with fewer than 3 sessions in the window or a span under 14 days. The other 1RM numbers (`est_1rm_now`, records, the graph's 1RM line) still count every set, as decided above.
- 1RM formulas (`WorkoutMathEngine.calculateOneRepMax`): Epley is `weight × (1 + reps / 30)`, Brzycki is `weight × 36 / (37 − reps)`, Lander is `weight × 100 / (101.3 − 2.67123 × reps)`; one rep is the weight itself, and nothing is estimated beyond 36 reps. The Epley option used to compute Brzycki's equation, so the two settings gave the same numbers; it is real Epley now (about 2% higher than Brzycki at 8 reps). Targets never depend on the formula; displayed estimates, records built on an estimate and back-off weights do, and the banner barely does, because it works on ratios.

### Search, suggestions and equipment

- Exercise search (`ExerciseSearch`) is forgiving: it ignores case, accents and extra or trailing spaces, accepts the words in any order, and tolerates a small typo in words of four letters or more (one edit, two from eight letters; a swap of neighbouring letters counts as one). Short words must match exactly. It is a yes or no filter; the lists keep their own order.
- Exercise suggestions (`WorkoutRecommendationEngine`): between sessions, the exercises you most often start with, with a session counting 4x when the one before it started like your last (`SUGGESTION_ROTATION_BONUS`), so a rotation suggests the next day of the cycle; during one, what followed the same exercises in past sessions. Both look at the last 50 sessions, each weighing 0.93 per session back (`SUGGESTION_RECENCY_DECAY`), so a changed routine shows within weeks. Archived exercises are dropped before the limit and never suggested. An exercise with no past session would match nothing and leave plain frequency, so during a session it counts as one step of unknown content: it matches whatever was at its place, and what followed that is suggested, with the usual exercise for that place second. Only order is used; a rule on the muscle category was rejected (the categories are coarse, and the order already answers it). Order-insensitive matching during a session was considered and left out.
- Equipment: machine, Smith machine, dumbbell, barbell, EZ bar, kettlebell, cable, resistance band, bodyweight, other. Icons Material lacks are custom in `EquipmentIcons`; keep Material as the icon library.

### Look

- Default theme: Neutral, a true greyscale scheme (MaterialKolor `PaletteStyle.Monochrome`, seed `NEUTRAL_THEME_SEED`), the same on every phone. System dynamic colors and the color presets stay as options; Pink was dropped to keep the presets on one row.
- App icon: Iron hexes, two interlocked hexagon links (strength that holds, one session linked to the next), as an iron glyph (`#2A2A2A`) on off-white (`#F4F4F2`). Android and web share the same points (`ic_launcher_foreground.xml`, `web/scripts/make-icons.mjs`). It replaced Iron rise, a chevron cut into one hexagon; a fist and a tilted version of the links were tried and dropped. The splash follows day and night (`splash_background`). Letter G marks were dropped because they read as Google.
- Screen orientation: locked to portrait in the manifest. Android 16 and later ignore the lock on large screens (tablets, unfolded foldables), which are accepted as untested. No landscape layouts.

### Web version

- A web version lives in `web/` (Log, History and Backup only, installed to the iPhone home screen from Safari, no Mac or Apple account). Its progression engines are a TypeScript port of the Kotlin ones and are held identical by golden scenarios: `GoldenFixtureTest` writes `shared/golden/progression.json` from the real engines, and a normal run fails if a rule changed without the fixtures being regenerated (`GOLDEN_WRITE=1`); the web tests then fail until the port matches. So a progression rule change touches both apps. Details in `docs/web_instructions.md`.

### Tips (built, switched off)

- v1 is completely free, with no tips. At realistic install numbers they would not cover what it takes to collect them. The tip feature is built and switched off with `AppFeatures.TIPS_ENABLED`: Support screen, sidebar entry, Stats support card and supporter badge, and billing never connects. Turning it on needs a decision outside the code.
- If tips return: a "Support Ferrea" screen in the sidebar with cosmetic perks only (badge, custom icon later).
- Tip tiers are final: Warm-up (€1.99, "Every program starts light."), Working set (€4.99, "The set that does the work."), Top set (€9.99, "The heaviest one of the day."). Product ids `tip_warmup`, `tip_working`, `tip_top` are permanent once created in Play Console.
- Each tier is a one-time purchase, and the Support screen states that a tip is optional.
- Tip tier icons: one, two and three chevrons, echoing the earlier Iron rise icon. Weight plate alternatives sit behind `DevFlags.USE_DISC_TIP_ICONS`.

## 10. Code map

| Need | Look at |
|---|---|
| Progression rules | `domain/progression/WorkoutEngine.kt`, `SingleMetricEngine`, `EngineDefaults`, `WorkoutMathEngine`, `WorkoutSessionEngine` |
| Card messages | `domain/mappers/ProgressionCategoryMapper.kt` |
| Suggested exercises | `WorkoutRecommendationEngine` |
| Strength curve (Stats > Overview) | `domain/progression/StrengthCurveEngine`; `feature/trend/general/components` (`StrengthCurveCard`, `StrengthDetailScreen`) |
| Text formatting | `domain/formatter/FerreaGrammarFormatter` |
| Languages | `res/values/strings.xml`, `res/values-it/strings.xml`, `domain/text/Words`, `core/locale` (`AppLocale`, `ResourcePhrases`), `res/xml/locales_config.xml` |
| Models | `domain/model/*` (`Exercise`, `ExerciseSet`, `StepScale`, `progression/*`, `SessionTrend`) |
| Unit conversion | `domain/units` (`UnitSystem`) |
| Settings and flags | `data/local/datastore` (`AppSettings`, `SettingsStore`, `SettingsLimits`, `AppState`, `AppStateStore`); `app/AppFeatures` (product switches, release too); `app/DevFlags` (debug-only test switches) |
| Logging screen | `feature/logging` (`ExerciseSuggestion` card, input panel); `feature/workout/WorkoutViewModel` |
| Notification | `feature/workout` (foreground service, notification manager/controller, Live Update builder with legacy fallback) |
| Navigation | `app/AppNavHost.kt` (fullscreen routes), `app/HomeShell.kt` (bottom-bar tab routes) |
| Unit tests | `app/src/test/java/com/ferrea/domain/progression/` (`WorkoutEngineTest`, `WorkoutEngineRepsOnlyTest`, `SingleMetricEngineTimedTest`, `SingleMetricTargetRuleTest`, `LighterSessionTest`, `BackOffTest`, `TrendLowRepTest`, `StrengthCurveEngineTest`); also `domain/search/ExerciseSearchTest`, `domain/importer/StrongImportTest`, `domain/backup/AutoBackupScheduleTest`, `domain/stats/*` |
| Exercise search | `domain/search/ExerciseSearch` (used by the library, the picker and the archive) |
| Web app (a very small Ferrea for an iPhone browser) | `web/`, rules in `docs/web_instructions.md`; shared scenarios in `shared/golden/progression.json`, written by `GoldenFixtureTest` |
| Backup, automatic backup, import | `feature/backup` (`BackupScreen`, `AutoBackupManager`, `StrongImportSheet`), `domain/backup/AutoBackupSchedule`, `domain/importer` (`StrongCsvParser`, `ExerciseNameMatcher`, `StrongImportPlanner`), `domain/repository/BackupRepository` |
| History | `feature/history` (session builder, exercise cards, edit sheet, date strip) |
| Stats tab (internally Trend) | `feature/trend/general`, `feature/trend/exercise`; summary export in `domain/stats` and `feature/trend/StatsExport` |
| Exercise library and archive | `feature/exercise` |
| Onboarding | `feature/onboarding` |
| Shared UI | `core/ui/components` (`FullscreenScaffold`, `AppModalSheet`, `EmptyStatePlaceholder`, `ScrolledTopBarFadeEdge`, `SectionHeader`, `IconBubble`, `LoadingContent`, `StatusLabel`, `ScreenIntro`, `ScreenFooter`, `InfoText`, and the Material 3 wrappers `AppDropdownMenu`, `AppSegmentedControl`, `AppLoadingIndicator`, `AppPrimaryButton`, `AppSlider`, `sheets/AppSheetState`), `core/ui/icons/EquipmentIcons`, `core/designsystem/AppAlpha`, `core/ui/components/rows` (`SegmentedRowSurface`, `SegmentedRowContent`), `core/designsystem/shapes/SegmentedShapes`, `core/ui/utils`, `core/validation/InputValidation` |
| Theme colors | `ui/theme` |
| Default exercises | `default_exercises.json` |

Layers: `domain` is pure Kotlin with no Android imports (known exception: engines still take `AppSettings` from `data`); `data` holds Room, DataStore, repositories; `core` is shared UI and formatting; `feature/*` are screens. ViewModels stop at screen level: composables below it receive plain data and lambdas, never a ViewModel, and `core` never depends on a feature.

Navigation uses type-safe Kotlin Serialization routes. `AppNavHost` manages root fullscreen destinations (`SettingsRoute`, `ExerciseLibraryRoute`), while `HomeShell` handles bottom tabs (`LogTab`, `HistoryTab`, `TrendTab`). Hoist navigation callbacks; never pass `NavController` below screen level.

Unit tests live in `app/src/test`. Modifications to progression rules or settings catalogs must pass existing tests (`WorkoutEngineTest`, `WorkoutEngineRepsOnlyTest`, `SettingsCatalogTest`).

## 11. Testing and pitfalls

- Engine and builder logic is pure and must have unit tests. For engine changes, write the scenario tests first.
- Existing tests must pass unchanged unless the change intentionally alters them.
- Always cover: first session, a cleared and a missed target, multiple goals in one session, warm-ups excluded, lighter back-off ignored, reps-only, tier boundaries, lb mode, session boundary at 4 hours, midnight crossing.
- Add migration tests for every schema change and import/export round-trip tests for format changes.

### Pitfalls found so far

- `groupIntoSessions` needs newest-first input; ascending input silently merges everything into one session.
- A session may start on one day and end on the next; assign it to the start day.
- `ProgressionState` is already in the display unit; sets from the database are in kg. Convert each exactly once.
- Float equality fails across conversions; use epsilon and 2-decimal display rounding.
- Warm-ups must be filtered in the ViewModel before engines, trend sessions, tonnage and the overall trend, but still shown in History.
- Format machine-readable output with a fixed locale.
- Archived exercises must still resolve their names in History and Stats.
- A chart or timer drawn on Canvas has no semantics unless you add them.
- Editable weight fields use `formatWeightInput` and `parseDecimalInput`. The stored text keeps a dot; `DecimalSeparatorTransformation` shows the device separator. `formatWeight` follows the locale and is for display only: "2,5" does not survive `toFloatOrNull`.
- `Modifier.clickable` outside a rounded `Surface` gives a square ripple.
- Scroll gesture totals such as `contentOffset` go stale when content changes without a gesture. Use the list state.
- Text drawn on an inverse surface (the graph tooltip) needs inverse text colors (`inverseOnSurface`), not the axis label color, or it disappears in dark theme.
- Anything that re-judges every past session must not copy or scan the whole history for each one: that is quadratic, or cubic when the judgement itself is.
  - The consistency grid (`trainingDays`) hands a weight exercise's judgement only the sets around the session (`contextSets`: the session, the completed sessions inside the 14-day lighter-session window and the first one beyond it), and the engines build per-session trend entries only for the latest `graphDepth` sessions and copy the earlier sets only when a judge is passed. A reps-only or timed exercise walks its whole history for its target, so it keeps the full prefix.
  - `TrainingDaysWindowTest` proves the windowed verdicts equal the full-history ones; `ScalingBenchmarkTest` (set `BANNER_REPLAY`) times the heavy calculations on synthetic 0.6 to 20 year histories into `app/build/scaling_benchmark.txt`. On the laptop the grid went from 40 s to 0.26 s at 10 years, and stays under half a second at 20.
- Avoid chatty copy and extra states: every new UI state multiplies tests.

## 12. Rejected and deferred

**Rejected**
- Independent per-set progression; paged or stacked modals for editing; expandable table rows; the "lifecycle" graph; session duration in the History hero; first-time exercise suggestions; computed `dropReps` prescriptions; charging for the download.

**Deferred**
- "Sets needed at target" gate (`setsRequired`, default 1). If ever built: one explicit per-exercise number, never derived from planned sets, mid-session goals wait for the count.
- Removing LIGHTER/HEAVIER: decide after real user feedback.
- Assisted exercises (less weight is harder): would need a third progression mode that flips the engine, back-off, alternatives and Stats. Only if users ask.
