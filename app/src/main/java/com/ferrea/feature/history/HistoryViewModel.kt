package com.ferrea.feature.history

import com.ferrea.domain.model.singleMetricUnit
import com.ferrea.domain.model.singleMetricCeiling
import com.ferrea.domain.TimeUnits
import com.ferrea.domain.model.buildLoggedSet
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferrea.app.di.DefaultDispatcher
import com.ferrea.app.di.IoDispatcher
import com.ferrea.core.datetime.DateUtils
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.data.local.datastore.SettingsStore
import com.ferrea.domain.model.DEFAULT_REPS_CEILING
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.stepScaleFor
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.progression.WorkoutEngine
import com.ferrea.domain.progression.targetRepsWhenLogged
import com.ferrea.domain.repository.ExerciseRepository
import com.ferrea.domain.repository.SetRepository
import com.ferrea.domain.units.fromKg
import com.ferrea.domain.units.toKg
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.ferrea.R
import com.ferrea.core.locale.appPlural

@HiltViewModel
class HistoryViewModel @Inject constructor(
    exerciseRepository: ExerciseRepository,
    private val setRepository: SetRepository,
    settingsStore: SettingsStore,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsStore.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings()
        )

    val allExercises: StateFlow<List<Exercise>> = exerciseRepository.allExercises
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allSets: StateFlow<List<ExerciseSet>> = setRepository.allSets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _todayMillis = MutableStateFlow(DateUtils.startOfDayMillis(System.currentTimeMillis()))

    /** Start of the current local day. It moves at midnight while the app stays open, see [refreshToday]. */
    val todayMillis: StateFlow<Long> = _todayMillis.asStateFlow()

    private val _selectedDateMillis = MutableStateFlow(_todayMillis.value)
    val selectedDateMillis: StateFlow<Long> = _selectedDateMillis.asStateFlow()

    /**
     * Moves "today" to the real current day. A screen kept open past midnight would otherwise keep
     * calling yesterday today. Whoever was looking at the old today follows to the new one.
     */
    fun refreshToday() {
        val newToday = DateUtils.startOfDayMillis(System.currentTimeMillis())
        val oldToday = _todayMillis.value
        if (newToday == oldToday) return
        val wasOnToday = _selectedDateMillis.value == oldToday
        _todayMillis.value = newToday
        if (wasOnToday) _selectedDateMillis.value = newToday
    }

    fun selectDate(dateMillis: Long) {
        _selectedDateMillis.value = dateMillis
    }

    /** A built day, tagged with the day it belongs to. */
    data class LoadedDay(val dayMillis: Long, val sessions: List<WorkoutSession>)

    /**
     * The last built day, or null until the database has answered once. Built from the
     * repository flows, not the [allSets] state (which starts empty), so the first value is real.
     * The screen shows it only when [LoadedDay.dayMillis] matches the selected day; while a newly
     * selected day is being built it counts as loading, so another day's content never flashes.
     */
    val loadedDay: StateFlow<LoadedDay?> = combine(
        setRepository.allSets,
        exerciseRepository.allExercises,
        _selectedDateMillis,
        settings
    ) { sets, exercises, selectedDay, _ ->
        withContext(defaultDispatcher) {
            val exercisesById = exercises.associateBy { it.id }
            val sessions = buildHistoryDay(
                allSets = sets,
                exercisesById = exercisesById,
                selectedDayMillis = selectedDay,
                // Status is judged as of that session, not as of now.
                progressionFor = { exId, sessionSets, evaluationTime ->
                    getExerciseProgression(exId, sessionSets, evaluationTime)
                }
            )
            LoadedDay(selectedDay, sessions)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    private var pendingDeletedSets: List<ExerciseSet>? = null

    fun getExerciseById(id: String): Exercise? {
        return allExercises.value.find { it.id == id }
    }

    fun getExerciseProgression(
        exerciseId: String,
        overrideSets: List<ExerciseSet>? = null,
        relativeTime: Long = System.currentTimeMillis(),
        computeTrends: Boolean = true
    ): ProgressionState {
        val exercise = getExerciseById(exerciseId) ?: return ProgressionState(
            category = ProgressionCategory.OTHER,
            latestWeight = 0f,
            latestReps = 0,
            latest1RM = 0f,
            previousWeight = 0f,
            previousReps = 0,
            previous1RM = 0f,
            nextWeight = 0f,
            progressionSuggestion = ProgressionSuggestion.StartTracking(10),
            daysCount = 0,
            bestWeight = 0f,
            bestReps = 0
        )
        val allExerciseSets = overrideSets ?: allSets.value.filter { it.exerciseId == exerciseId }
        val rawSets = allExerciseSets.filter { !it.isWarmup }

        val categoryEvaluator: ((List<ExerciseSet>, Long) -> ProgressionCategory)? = if (computeTrends) {
            { evalSets, evalTime ->
                val p = getExerciseProgression(exerciseId, evalSets, evalTime, false)
                p.category
            }
        } else null

        val metricUnit = exercise.singleMetricUnit()
        if (metricUnit != null) {
            return WorkoutEngine.calculateSingleMetricProgression(
                sets = rawSets,
                ceiling = exercise.singleMetricCeiling(),
                unit = metricUnit,
                relativeTime = relativeTime,
                settings = settings.value,
                categoryEvaluator = categoryEvaluator
            )
        }

        val unit = settings.value.unitSystem
        val convertedSets = rawSets.map { it.copy(weight = unit.fromKg(it.weight)) }

        // History only looks back, so each day is judged with the target it was logged with.
        return WorkoutEngine.calculateProgressionOfExercise(
            convertedSets,
            rawSets.targetRepsWhenLogged(exercise.preferredTargetReps),
            exercise.stepScaleFor(unit),
            relativeTime,
            settings = settings.value,
            categoryEvaluator = categoryEvaluator
        )
    }

    fun deleteSets(setsToDelete: List<ExerciseSet>, onShowSnackbar: (message: String) -> Unit) {
        if (setsToDelete.isEmpty()) return
        pendingDeletedSets = setsToDelete
        val setIds = setsToDelete.map { it.id }
        viewModelScope.launch(ioDispatcher) {
            setRepository.deleteSetsByIds(setIds)
            val message = appPlural(R.plurals.sets_deleted, setsToDelete.size, setsToDelete.size)
            onShowSnackbar(message)
        }
    }

    fun undoDeleteSets() {
        val setsToRestore = pendingDeletedSets ?: return
        pendingDeletedSets = null
        viewModelScope.launch(ioDispatcher) {
            setRepository.insertSets(setsToRestore)
        }
    }

    /**
     * A starting point for adding a set to a past day: the exercise's last set before that day ends,
     * placed one minute after the day's last set so it joins that session, or at noon on an empty day.
     */
    fun newSetTemplate(exerciseId: String, dayMillis: Long): ExerciseSet {
        val dayEnd = dayMillis + TimeUnits.DAY_MS
        val lastOfExercise = allSets.value
            .filter { it.exerciseId == exerciseId && it.timestamp < dayEnd && !it.isWarmup }
            .maxByOrNull { it.timestamp }
        val lastOfDay = allSets.value
            .filter { it.timestamp in dayMillis until dayEnd }
            .maxByOrNull { it.timestamp }
        val exercise = getExerciseById(exerciseId)
        val isTimed = exercise?.progressionMode == ProgressionMode.TIMED

        return ExerciseSet(
            exerciseId = exerciseId,
            reps = if (isTimed) 0 else lastOfExercise?.reps ?: exercise?.preferredTargetReps ?: 10,
            weight = lastOfExercise?.weight ?: 0f,
            note = "",
            durationSeconds = if (isTimed) lastOfExercise?.durationSeconds ?: DEFAULT_NEW_TIMED_SET_SECONDS else null,
            timestamp = lastOfDay?.let { clampAddTime(it.timestamp + TimeUnits.MINUTE_MS, dayEnd) }
                ?: (dayMillis + NOON_MS)
        )
    }

    /**
     * The next set for an exercise already on a History card: a copy of its last working set there
     * (or its last set, if all were warm-ups), one minute later, never later than now.
     */
    fun nextSetTemplate(cardSets: List<ExerciseSet>, dayMillis: Long): ExerciseSet? {
        val last = cardSets.maxByOrNull { it.timestamp } ?: return null
        val source = cardSets.filter { !it.isWarmup }.maxByOrNull { it.timestamp } ?: last
        return ExerciseSet(
            exerciseId = last.exerciseId,
            reps = source.reps,
            weight = source.weight,
            note = "",
            durationSeconds = source.durationSeconds,
            timestamp = clampAddTime(last.timestamp + TimeUnits.MINUTE_MS, dayMillis + TimeUnits.DAY_MS)
                .coerceAtLeast(last.timestamp)
        )
    }

    private fun clampAddTime(time: Long, dayEnd: Long): Long =
        time.coerceAtMost(dayEnd - TimeUnits.MINUTE_MS).coerceAtMost(System.currentTimeMillis())

    fun addPastSet(
        exerciseId: String,
        reps: Int,
        weight: Float,
        isWarmup: Boolean,
        timestamp: Long,
        durationSeconds: Int? = null
    ) {
        val exercise = getExerciseById(exerciseId)
        val newSet = buildLoggedSet(
            exerciseId = exerciseId,
            exercise = exercise,
            reps = reps,
            weight = weight,
            unit = settings.value.unitSystem,
            timestamp = timestamp,
            isWarmup = isWarmup,
            targetRepsAtLog = exercise?.preferredTargetReps,
            now = System.currentTimeMillis(),
            durationSeconds = durationSeconds
        )
        viewModelScope.launch(ioDispatcher) {
            setRepository.insert(newSet)
        }
    }

    fun updateSetRepsAndWeight(
        setId: Long,
        reps: Int,
        weight: Float,
        isWarmup: Boolean? = null,
        durationSeconds: Int? = null
    ) {
        val currentSet = allSets.value.firstOrNull { it.id == setId } ?: return
        val unit = settings.value.unitSystem
        val weightKg = unit.toKg(weight)
        val now = System.currentTimeMillis()
        viewModelScope.launch(ioDispatcher) {
            setRepository.update(currentSet.copy(
                reps = reps,
                weight = weightKg,
                durationSeconds = durationSeconds ?: currentSet.durationSeconds,
                isWarmup = isWarmup ?: currentSet.isWarmup,
                updatedAt = now
            ))
        }
    }
}

private const val NOON_MS = 12 * TimeUnits.HOUR_MS

/** Where a new timed set added on a past day starts when the exercise has no earlier set. */
private const val DEFAULT_NEW_TIMED_SET_SECONDS = 30
