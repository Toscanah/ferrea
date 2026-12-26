package com.ferrea.domain.progression

import com.ferrea.useEnglishText
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.mappers.toDisplayMessage
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.StepTier
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.TargetOption
import com.ferrea.domain.units.UnitSystem
import java.io.File
import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/**
 * The contract between this app and the web app in `web/`. It runs the real progression engines on a few
 * hundred seeded scenarios and writes inputs plus exact outputs to `shared/golden/progression.json`; the
 * web tests assert that the TypeScript port reproduces every one.
 *
 * A normal run only CHECKS that the committed file still matches the engines, so changing a rule without
 * regenerating the fixtures fails here. After an intentional rule change, regenerate with the environment
 * variable GOLDEN_WRITE set (and then rerun the web tests).
 *
 * Weights are multiples of 0.5 and steps are 2, 2.5 or 5 on purpose: they are exact in 32-bit floats, so
 * the numbers compare exactly in JavaScript.
 */
class GoldenFixtureTest {

    private val prettyJson = Json { prettyPrint = true }
    init {
        useEnglishText()
    }

    private val settings = AppSettings()
    private val day = 24 * 60 * 60 * 1000L
    private val hour = 60 * 60 * 1000L
    private val base = 1_700_000_000_000L

    private fun num(v: Float): JsonPrimitive = JsonPrimitive(v.toDouble())

    private fun option(o: TargetOption?): JsonElement =
        if (o == null) JsonNull else buildJsonObject { put("weight", num(o.weight)); put("reps", o.reps) }

    private fun reasonJson(r: MetricReason): JsonObject = buildJsonObject {
        when (r) {
            is MetricReason.FirstSession -> put("type", "FirstSession")
            is MetricReason.Target -> { put("type", "Target"); put("target", r.target); put("lastBest", r.lastBest); put("held", r.held) }
            is MetricReason.Remaining -> { put("type", "Remaining"); put("target", r.target); put("repsLeft", r.repsLeft) }
            is MetricReason.GoalReached -> { put("type", "GoalReached"); put("cleared", r.cleared); put("nextTarget", r.nextTarget) }
            is MetricReason.AtCeiling -> { put("type", "AtCeiling"); put("ceiling", r.ceiling) }
        }
    }

    private fun suggestionJson(s: ProgressionSuggestion): JsonObject = buildJsonObject {
        when (s) {
            is ProgressionSuggestion.StartTracking -> { put("type", "StartTracking"); put("targetReps", s.targetReps) }
            is ProgressionSuggestion.OverloadReady -> {
                put("type", "OverloadReady"); put("targetReps", s.targetReps)
                put("nextWeight", num(s.nextWeight)); put("lighterSessionSkipped", s.lighterSessionSkipped)
            }
            is ProgressionSuggestion.GoalReached -> {
                put("type", "GoalReached"); put("nextWeight", num(s.nextWeight))
                put("targetReps", s.targetReps); put("weight", num(s.weight))
            }
            is ProgressionSuggestion.BuildVolume -> {
                put("type", "BuildVolume"); put("lighterSessionSkipped", s.lighterSessionSkipped)
                put("reason", buildJsonObject {
                    when (val r = s.reason) {
                        is ProgressionSuggestion.VolumeReason.Overshoot -> {
                            put("type", "Overshoot"); put("targetReps", r.targetReps); put("nextWeight", num(r.nextWeight))
                        }
                        is ProgressionSuggestion.VolumeReason.RepsRemaining -> {
                            put("type", "RepsRemaining"); put("repsLeft", r.repsLeft)
                            put("targetReps", r.targetReps); put("weight", num(r.weight))
                        }
                        is ProgressionSuggestion.VolumeReason.ShortOnReps -> {
                            put("type", "ShortOnReps"); put("repsShort", r.repsShort)
                            put("targetReps", r.targetReps); put("nextWeight", num(r.nextWeight))
                        }
                        is ProgressionSuggestion.VolumeReason.StandardTarget -> {
                            put("type", "StandardTarget"); put("targetReps", r.targetReps); put("nextWeight", num(r.nextWeight))
                        }
                    }
                })
            }
            is ProgressionSuggestion.SingleMetric -> {
                put("type", "SingleMetric"); put("unit", s.unit.name); put("reason", reasonJson(s.reason))
            }
        }
    }

    private fun stateJson(state: ProgressionState): JsonObject = buildJsonObject {
        put("category", state.category.name)
        put("nextWeight", num(state.nextWeight))
        put("backOff", option(state.backOff))
        put("suggestion", suggestionJson(state.progressionSuggestion))
        put("repsAtNextWeight", state.repsAtNextWeight)
        put("daysCount", state.daysCount)
        put("setsToday", state.setsToday)
        put("sessionLastWeight", num(state.sessionLastWeight))
        put("sessionLastReps", state.sessionLastReps)
        put("latestWeight", num(state.latestWeight))
        put("latestReps", state.latestReps)
        put("previousWeight", num(state.previousWeight))
        put("previousReps", state.previousReps)
        put("previousSessionSetCount", state.previousSessionSets.size)
        put("lighterSession", option(state.lighterSession))
        put("staleSessionsCount", state.staleSessionsCount)
        put("targetMatrix", buildJsonArray { state.targetMatrix.forEach { add(option(it)) } })
        val (label, message) = state.progressionSuggestion.toDisplayMessage(UnitSystem.METRIC, state.repsAtNextWeight)
        put("displayLabel", label)
        put("displayMessage", message)
    }

    private fun buildCase(seed: Int): JsonObject {
        val rnd = Random(seed)
        val repsOnly = rnd.nextInt(10) < 3
        val targetReps = listOf(6, 8, 10, 12, 15)[rnd.nextInt(5)]
        val stepBase = listOf(2f, 2.5f, 5f)[rnd.nextInt(3)]
        val tiers = if (!repsOnly && rnd.nextInt(5) == 0) listOf(StepTier(from = 20f, step = stepBase * 2)) else emptyList()
        val ceiling = 20
        val scale = StepScale(base = stepBase, tiers = tiers)

        val sessionCount = rnd.nextInt(0, 8)
        var level = (20 + rnd.nextInt(0, 60)).toFloat()
        var time = base
        val sets = mutableListOf<ExerciseSet>()
        var id = 1L
        repeat(sessionCount) { s ->
            time += (1 + rnd.nextInt(0, 20)) * day + rnd.nextInt(0, 6) * hour
            val lighter = !repsOnly && rnd.nextInt(8) == 0
            val sessionWeight = if (repsOnly) 0f else {
                val w = if (lighter) level * 0.6f else level
                Math.round(w / stepBase) * stepBase
            }
            val setCount = rnd.nextInt(1, 6)
            var t = time
            repeat(setCount) {
                t += (2 + rnd.nextInt(0, 4)) * 60_000L
                val maxReps = targetReps + 2
                var reps = rnd.nextInt(maxOf(1, targetReps - 6), maxReps + 1)
                var weight = sessionWeight
                if (!repsOnly && rnd.nextInt(14) == 0) { reps = 1; weight = sessionWeight + 2 * stepBase }
                if (repsOnly) reps = rnd.nextInt(1, 25)
                sets += ExerciseSet(id++, "x", reps, weight, "", t)
            }
            if (!repsOnly && rnd.nextInt(3) == 0) level += stepBase * rnd.nextInt(0, 3)
            time = t
            // Sometimes a second session on the same day, hours apart.
            if (s < sessionCount - 1 && rnd.nextInt(6) == 0) time += 5 * hour
        }

        val lastTime = sets.maxOfOrNull { it.timestamp } ?: base
        val relativeTime = when (rnd.nextInt(3)) {
            0 -> lastTime + rnd.nextInt(1, 200) * 60_000L       // inside the same session
            1 -> lastTime + 5 * hour + rnd.nextInt(0, 3) * day  // a new session
            else -> lastTime + (1 + rnd.nextInt(0, 40)) * day
        }
        // Sometimes a session is already running: today's sets after the cut.
        var ordered = sets.sortedBy { it.timestamp }
        // Sometimes the rep target was changed partway: the older sets remember the previous one. Drawn from
        // its own generator, so the rest of a case does not move.
        val change = Random(seed + 10_000)
        if (!repsOnly && ordered.size > 1 && change.nextInt(3) == 0) {
            val before = targetReps + listOf(-4, -2, 2, 4)[change.nextInt(4)]
            val cut = change.nextInt(1, ordered.size)
            ordered = ordered.mapIndexed { i, s -> s.copy(targetRepsAtLog = if (i < cut) before else targetReps) }
        }

        val state = if (repsOnly) {
            WorkoutEngine.calculateSingleMetricProgression(ordered, ceiling, MetricUnitReps, relativeTime, settings)
        } else {
            WorkoutEngine.calculateProgressionOfExercise(ordered, targetReps, scale, relativeTime, settings)
        }

        return buildJsonObject {
            put("name", "case-$seed")
            put("mode", if (repsOnly) "REPS_ONLY" else "WEIGHT_REPS")
            put("targetReps", targetReps)
            put("stepBase", num(stepBase))
            put("tiers", buildJsonArray { tiers.forEach { add(buildJsonObject { put("from", num(it.from)); put("step", num(it.step)) }) } })
            put("ceiling", ceiling)
            put("relativeTime", relativeTime)
            put("sets", buildJsonArray {
                ordered.forEach {
                    add(buildJsonObject {
                        put("timestamp", it.timestamp); put("weight", num(it.weight)); put("reps", it.reps)
                        it.targetRepsAtLog?.let { then -> put("targetRepsAtLog", then) }
                    })
                }
            })
            put("expected", stateJson(state))
        }
    }

    private fun fixture(): String {
        val cases = JsonArray((1..400).map { buildCase(it) })
        val root = buildJsonObject {
            put("note", "Written by GoldenFixtureTest from the real engines. Regenerate with GOLDEN_WRITE=1.")
            put("cases", cases)
        }
        return prettyJson.encodeToString(JsonElement.serializer(), root) + "\n"
    }

    @Test
    fun theCommittedFixturesMatchTheEngines() {
        val file = File("../shared/golden/progression.json")
        val current = fixture()
        if (System.getenv("GOLDEN_WRITE") != null) {
            file.parentFile?.mkdirs()
            file.writeText(current)
            return
        }
        if (!file.exists()) fail("shared/golden/progression.json is missing. Run this test once with GOLDEN_WRITE=1.")
        assertEquals(
            "The progression engines no longer match shared/golden/progression.json. If the change is intended, " +
                "regenerate with GOLDEN_WRITE=1 and rerun the web tests.",
            file.readText().replace("\r\n", "\n"), current
        )
    }

    private companion object {
        val MetricUnitReps = com.ferrea.domain.model.progression.MetricUnit.REPS
    }
}
