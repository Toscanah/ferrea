"""Writes app/src/demo/assets/demo_history.json: an invented year of training for the demo build.

Nothing here comes from real data. A made-up lifter gets stronger on a slowing curve, loses a little
in a three-week break, and follows Ferrea's own rule: the weight goes up one step after the target is
reached, and stays when it is missed. The output is the same on every run.

Timestamps are wall-clock times written as if they were UTC. The app moves them to the phone's time
zone and shifts them so the last session was yesterday (DemoHistory.kt).

Run from the project root: python scripts/make_demo_history.py
"""
import json
import math
import random
from datetime import datetime, timedelta, timezone

WEEKS = 58
SEED = 80
BREAK = range(33, 36)  # weeks with nothing logged
START = datetime(2025, 1, 6, tzinfo=timezone.utc)  # a Monday; only the spacing matters

# id: (target reps, step kg, first weight, strength gained over the whole period)
LIFTS = {
    "32": (8, 2.5, 50, 0.42),   # Barbell Bench Press
    "2": (10, 2, 16, 0.50),     # Dumbbell Incline Chest Press
    "10": (10, 2, 14, 0.30),    # Dumbbell Shoulder Press
    "11": (15, 2, 6, 0.36),     # Dumbbell Lateral Raise
    "14": (12, 5, 20, 0.60),    # Cable Triceps Pushdown
    "48": (8, 2.5, 45, 0.45),   # Barbell Row
    "4": (10, 5, 40, 0.50),     # Wide-Grip Lat Pulldown
    "51": (15, 5, 15, 0.40),    # Cable Face Pull
    "28": (12, 2, 10, 0.30),    # Dumbbell Biceps Curl
    "17": (8, 2.5, 60, 0.62),   # Barbell Squat
    "18": (8, 2.5, 55, 0.70),   # Barbell Romanian Deadlift
    "19": (10, 5, 100, 0.75),   # Machine Leg Press
    "20": (12, 5, 30, 0.36),    # Machine Leg Curl
    "21": (15, 5, 45, 0.45),    # Machine Calf Raise
    "16": (12, 2, 12, 0.28),    # Dumbbell Hammer Curl
}
PUSH = ["32", "2", "10", "11", "14"]
PULL = ["50", "48", "4", "51", "28"]
LEGS = ["17", "18", "19", "20", "21", "plank"]
WARMUPS = {"32", "48", "17", "18"}
# Lifts on a good run in the last three weeks, so the demo opens on new targets as well as plateaus.
PEAKING = {"32", "2", "4", "17", "19", "21", "16"}
HAMMER_CURL_FROM = 26  # added later, as people do

NOTES = {("17", 20): "Belt from here on", ("32", 41): "Paused reps", ("18", 50): "Straps"}


def strength(week, gain):
    """Relative strength: quick at first, then slower, with a dip after the break."""
    trained = week if week < BREAK.start else week - len(BREAK)
    grown = gain * (1 - math.exp(-trained / 70)) / (1 - math.exp(-(WEEKS - len(BREAK)) / 70))
    dip = 0.06 * math.exp(-(week - BREAK.stop) / 1.8) if week >= BREAK.stop else 0
    return 1 + grown - dip


def main():
    rng = random.Random(SEED)
    weight = {k: v[2] for k, v in LIFTS.items()}
    cleared = {k: False for k in LIFTS}
    back_from_break = set()
    single = {"50": 5, "plank": 40}
    sets = []

    def log(at, exercise, reps=0, kg=0.0, seconds=None, warmup=False, note=""):
        entry = {"exerciseId": exercise, "reps": reps, "weight": kg, "timestamp": int(at.timestamp() * 1000)}
        if seconds is not None:
            entry["durationSeconds"] = seconds
        if warmup:
            entry["isWarmup"] = True
        if note:
            entry["note"] = note
        sets.append(entry)

    def lift(at, exercise, week):
        target, step, first, gain = LIFTS[exercise]
        if week >= BREAK.stop and exercise not in back_from_break:
            back_from_break.add(exercise)
            weight[exercise] = max(first, weight[exercise] - 2 * step)
        elif cleared[exercise]:
            weight[exercise] += step
        kg = weight[exercise]
        # The first weight is one the lifter can just about do for the target.
        one_rep_max = first * (1 + (target + 0.5) / 30) * strength(week, gain) * rng.gauss(1, 0.017)
        if exercise in PEAKING and week >= WEEKS - 3:
            one_rep_max *= 1 + 0.025 * (week - (WEEKS - 4))
        reps = int(30 * (one_rep_max / kg - 1))
        reps = max(target // 2 + 1, min(reps, target + rng.choice([0, 0, 1])))
        cleared[exercise] = reps >= target
        if exercise in WARMUPS:
            log(at, exercise, 8, round(kg * 0.55 / step) * step, warmup=True)
            at += timedelta(minutes=2, seconds=rng.randint(0, 40))
        log(at, exercise, reps, kg, note=NOTES.pop((exercise, week), ""))
        at += timedelta(minutes=2, seconds=rng.randint(20, 80))
        log(at, exercise, max(target // 2 + 1, reps - rng.choice([0, 1, 1, 2])), kg)
        at += timedelta(minutes=2, seconds=rng.randint(20, 80))
        lighter = kg - max(1, round(kg * 0.1 / step)) * step
        log(at, exercise, min(target + 1, reps + rng.choice([0, 1, 2])), lighter)
        return at + timedelta(minutes=3, seconds=rng.randint(0, 60))

    def hold_or_reps(at, exercise, week):
        gained = strength(week, 1.0) - 1
        best = round(5 + 9 * gained + rng.gauss(0, 0.6)) if exercise == "50" else round(40 + 65 * gained + rng.gauss(0, 4))
        for drop in (0, 1, 2) if exercise == "50" else (0, 6, 11):
            if exercise == "50":
                log(at, exercise, max(2, best - drop))
            else:
                log(at, exercise, seconds=max(20, best - drop))
            at += timedelta(minutes=2, seconds=rng.randint(10, 60))
        return at + timedelta(minutes=1)

    rotation = [PUSH, PULL, LEGS]
    turn = 1  # so the last workout is legs, and the next one starts with the bench
    for week in range(WEEKS):
        if week in BREAK:
            continue
        days = [0, 2, 4] + ([5] if rng.random() < 0.35 else [])
        if week < WEEKS - 3 and rng.random() < 0.15:
            days.pop(rng.randrange(len(days)))
        if week == WEEKS - 1:
            days = [0, 2, 4]
        for day in days:
            at = START + timedelta(weeks=week, days=day, hours=18, minutes=rng.randint(0, 35))
            plan = list(rotation[turn % 3])
            if plan[0] == PULL[0] and week >= HAMMER_CURL_FROM:
                plan.append("16")
            turn += 1
            for exercise in plan:
                at = lift(at, exercise, week) if exercise in LIFTS else hold_or_reps(at, exercise, week)

    path = "app/src/demo/assets/demo_history.json"
    with open(path, "w", encoding="utf-8", newline="\n") as out:
        out.write('{"formatVersion":2,"weightUnit":"kg","sets":[\n')
        out.write(",\n".join(json.dumps(s, separators=(",", ":")) for s in sets))
        out.write("\n]}\n")

    print(len(sets), "sets; last plan:", ["push", "pull", "legs"][(turn - 1) % 3])
    for k in LIFTS:
        tops = {}
        for s in sets:
            if s["exerciseId"] == k and not s.get("isWarmup"):
                d = s["timestamp"] // 86400000
                tops[d] = max(tops.get(d, (0, 0)), (s["weight"], s["reps"]))
        print(k.rjust(3), "target", LIFTS[k][0], [f"{w:g}x{r}" for w, r in list(tops.values())[:2]], "...",
              [f"{w:g}x{r}" for w, r in list(tops.values())[-6:]])


if __name__ == "__main__":
    main()
