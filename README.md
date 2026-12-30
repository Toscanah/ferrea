# Ferrea

An Android gym tracker with one idea: every exercise has a rep target. Reach it with your heaviest set and the target weight goes up one step. Miss it and the weight stays. The app shows the next target, and you decide what to lift.

No accounts, no ads, no routines to set up, and no network access.

<p align="center">
  <img src="docs/screenshots/log.png" width="29%" alt="Log: a bench press target just cleared, the next one, and today's warm-up and working set">&nbsp;&nbsp;
  <img src="docs/screenshots/history.png" width="29%" alt="History: one session, with its sets and the targets it cleared">&nbsp;&nbsp;
  <img src="docs/screenshots/stats.png" width="29%" alt="Stats: the Typical lift curve, tonnage, new targets and same targets">
</p>
<p align="center">
  <img src="docs/screenshots/typical_lift.png" width="29%" alt="Typical lift: the curve, and how far each lift has moved">&nbsp;&nbsp;
  <img src="docs/screenshots/by_exercise.png" width="29%" alt="By exercise: the next squat target and its graph">&nbsp;&nbsp;
  <img src="docs/screenshots/consistency.png" width="29%" alt="Consistency: a grid of the last twelve weeks">
</p>

The training in these pictures is invented. The app is grey by default, as in the first row. The second row uses the blue theme, and you can pick any other color.

## What it does

You log a set in a couple of taps, with the target at the top of the screen and the controls at the bottom. Sessions are detected on their own. After each set the app says what comes next, and a heavy single, a deload or one bad day does not move your target by accident.

There are graphs and records for each exercise, total tonnage, a consistency grid, and a "Typical lift" curve that covers all your lifts at once.

Your data stays on the phone. You can save a JSON backup, have one written automatically to a folder you pick, or import your history from Strong.

## Why it exists

I had trained for years without ever tracking it. I knew the theory: add reps, then weight, and repeat. In practice, I kept lifting the same weights.

In spring 2026 I wanted to learn Kotlin, so I made a small app for myself and the gym I went to. The rule took about five minutes to come up with: reach a number of reps, and the app tells you the next weight. That is still the rule today.

I didn't expect much from it, but a line of text telling me what to try next was enough to make me try it. It got me to push my sets harder, and it taught me that one more rep counts as progress and that the weight can't go up every session.

Most of the work since then has gone into the cases that simple rule gets wrong: a bad day, a lighter week, a single heavy lift, a long break.

## How it was built

Ferrea began as a side project to work on in spare moments at university, written almost entirely by AI: first Copilot in Android Studio, then Gemini, now mostly Claude. What is mine: the product, the interface, the progression rules, the decisions about what to leave out, and the testing, including daily use on my own phone at the gym.

The rules and decisions are written down in [docs/ai_instructions.md](docs/ai_instructions.md), the same file the agents work from. It records what was chosen, what was rejected and why.

## Three decisions

### There is no "start workout" button

Most trackers ask you to start a session, pick a routine and finish it. In Ferrea you only log sets: anything closer than four hours apart is one session, and it belongs to the day it started. There is nothing to forget to press, and training past midnight does not split a workout.

### A forgotten set is added by position, not by clock time

You rarely remember when you did a set, but you know it came between the second and the third. In History the sets of that day show with a plus between them: tap the gap, and the time follows.

### A trend label became a curve

The first overview said things like "Increasing", which restated a number and only looked at recent weeks. It was replaced by one curve that fits all lifts together, so swapping exercises does not move it. Its percentage reads as "weight for the same reps", which means something at the rack.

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

On Windows use `.\gradlew.bat`.

To try the app without a year of logging, build the demo:

```
./gradlew assembleDemo
```

It is the release app filled with an invented year of training that always ends yesterday. It has its own application ID, so it installs next to a real Ferrea and does not touch its data. The APK is in `app/build/outputs/apk/demo/`.

For the web app:

```
cd web
npm ci
npm test
npm run dev
```

## Name

*Ferrea* is Italian for "of iron". The weights are the obvious part. The other is *volontà ferrea*, an iron will: the phrase the name reminded me of.

The app can tell you the next weight. Putting it on the bar and working for the reps is still up to you.
