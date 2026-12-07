# Ferrea

An Android gym tracker with one idea: every exercise has a rep target. Reach it with your heaviest set and the target weight goes up one step. Miss it and the weight stays. The app shows the next target, and you decide what to lift.

No accounts, no ads, no routines to set up, and no network access.

<!-- Screenshots: add 4 to 6 under docs/screenshots/ and link them here (Log, History, Stats, Typical lift). -->

## What it does

- **Log sets fast.** The target is on top, the controls are at the bottom, and sessions are detected on their own.
- **Say what is next.** A heavy single, a deload or one bad day does not move your target by accident.
- **Show how you are doing.** Per-exercise graphs, records, tonnage, consistency, and one "Typical lift" curve across all your lifts.
- **Keep your data yours.** Everything stays on the phone, with JSON backup, automatic backup to a folder you pick, and import from Strong.

## How it was built

I built Ferrea for my own training. The code was written largely by AI coding agents (mostly Claude). What is mine: the product, the interface, the progression rules, the decisions about what to leave out, and the testing, including daily use on my own phone at the gym.

The rules and decisions are written down in [docs/ai_instructions.md](docs/ai_instructions.md), the same file the agents work from. It records what was chosen, what was rejected and why.

## Three decisions

**There is no "start workout" button.** Most trackers ask you to start a session, pick a routine and finish it. In Ferrea you only log sets: anything closer than four hours apart is one session, and it belongs to the day it started. There is nothing to forget to press, and training past midnight does not split a workout.

**A forgotten set is added by position, not by clock time.** You rarely remember when you did a set, but you know it came between the second and the third. In History the sets of that day show with a plus between them: tap the gap, and the time follows.

**A trend label became a curve.** The first overview said things like "Increasing", which restated a number and only looked at recent weeks. It was replaced by one curve that fits all lifts together, so swapping exercises does not move it. Its percentage reads as "weight for the same reps", which means something at the rack.

## Under the hood

- Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore. Android 11 and later.
- The progression engines are pure Kotlin and stateless: everything is derived from the logged sets.
- More than 400 unit tests cover the rules and statistics.
- A small [web version](web/) for iPhone browsers has a TypeScript port of the engines, held identical to the Kotlin ones by [shared scenarios](shared/golden/progression.json).

## Build

Open the project in Android Studio, or with `JAVA_HOME` set to its JDK:

```
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

On Windows use `.\gradlew.bat`. For the web app:

```
cd web
npm ci
npm test
npm run dev
```

## Name

Ferrea is Italian for "of iron". The code still uses the working name, `com.ghisa`.
