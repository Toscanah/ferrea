package com.ferrea.feature.logging

import com.ferrea.data.session.CurrentExerciseHolder
import com.ferrea.domain.model.buildLoggedSet
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferrea.app.di.IoDispatcher
import com.ferrea.core.datetime.DateUtils
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.data.local.datastore.SettingsStore
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.DEFAULT_REPS_CEILING
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.singleMetricCeiling
import com.ferrea.domain.model.singleMetricUnit
import com.ferrea.domain.model.stepScaleFor
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.WorkoutEngine
import com.ferrea.domain.repository.ExerciseRepository
import com.ferrea.domain.repository.SetRepository
import com.ferrea.domain.units.fromKg
import com.ferrea.domain.units.stepFor
import com.ferrea.feature.workout.WorkoutNotificationController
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
import com.ferrea.R
import com.ferrea.core.locale.appString

private const val SELECTED_EXERCISE_KEY = "selected_logging_exercise_id"

@HiltViewModel
class LoggingViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val setRepository: SetRepository,
    private val settingsStore: SettingsStore,
    private val notificationController: WorkoutNotificationController,
    private val savedStateHandle: SavedStateHandle,
    private val currentExercise: CurrentExerciseHolder,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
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

    val activeExercises: StateFlow<List<Exercise>> = exerciseRepository.activeExercises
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

    private val _selectedLoggingExerciseId =
        MutableStateFlow(savedStateHandle[SELECTED_EXERCISE_KEY] ?: "-1")
    val selectedLoggingExerciseId: StateFlow<String> = _selectedLoggingExerciseId.asStateFlow()

    init {
        // A selection restored after process death is shared with Stats too.
        currentExercise.set(_selectedLoggingExerciseId.value)

        viewModelScope.launch {
            allSets.collect { sets ->
                if (_selectedLoggingExerciseId.value == "-1" && sets.isNotEmpty()) {
                    val latestSet = sets.maxByOrNull { it.timestamp }
                    if (latestSet != null) {
                        val now = System.currentTimeMillis()
                        val isSetToday = DateUtils.daysBetween(latestSet.timestamp, now) == 0
                        val diff = now - latestSet.timestamp
                        if (isSetToday && diff in 0L..EngineDefaults.REST_TIMER_ACTIVE_WINDOW_MS) {
                            setSelectedExercise(latestSet.exerciseId)
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            combine(
                _selectedLoggingExerciseId,
                allExercises,
                allSets,
                settings
            ) { exerciseId, _, _, _ ->
                exerciseId
            }.collect { exerciseId ->
                if (exerciseId != "-1") {
                    updateActiveSessionNotification(exerciseId)
                }
            }
        }
    }

    fun getExerciseById(id: String): Exercise? {
        return allExercises.value.find { it.id == id }
    }

    fun getTargetReps(exerciseId: String): Int =
        getExerciseById(exerciseId)?.preferredTargetReps ?: 0

    fun getWeightStep(exerciseId: String): Float =
        getExerciseById(exerciseId)?.stepFor(settings.value.unitSystem) ?: 0f

    fun getWeightScale(exerciseId: String): StepScale {
        val exercise = getExerciseById(exerciseId) ?: return StepScale.uniform(
            if (settings.value.unitSystem == UnitSystem.IMPERIAL) 5f else 2.5f
        )
        return exercise.stepScaleFor(settings.value.unitSystem)
    }

    fun getExerciseName(exerciseId: String): String =
        getExerciseById(exerciseId)?.name ?: appString(R.string.common_no_exercise_selected)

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

        return WorkoutEngine.calculateProgressionOfExercise(
            convertedSets,
            exercise.preferredTargetReps,
            exercise.stepScaleFor(unit),
            relativeTime,
            settings = settings.value,
            categoryEvaluator = categoryEvaluator
        )
    }

    fun updateActiveSessionNotification(
        exerciseId: String?,
        isSetJustAdded: Boolean = false,
        setTimestamp: Long = System.currentTimeMillis(),
        justAdded: ExerciseSet? = null
    ) {
        if (exerciseId == null || exerciseId == "-1") {
            notificationController.cancelNotification()
            return
        }

        val exercise = getExerciseById(exerciseId)
        val isEnabled = settings.value.activeSessionNotification
        if (!isEnabled || exercise == null) {
            notificationController.cancelNotification()
            return
        }

        val setsOverride = justAdded?.let { added ->
            allSets.value.filter {
                it.exerciseId == exerciseId &&
                it.id != added.id &&
                !(it.timestamp == added.timestamp && it.reps == added.reps && it.weight == added.weight &&
                    it.durationSeconds == added.durationSeconds)
            } + added
        }

        val progressionState = getExerciseProgression(exerciseId, setsOverride)

        notificationController.updateNotification(
            exercise = exercise,
            progressionState = progressionState,
            unit = settings.value.unitSystem,
            isNotificationEnabled = isEnabled,
            isSetJustAdded = isSetJustAdded,
            setTimestamp = setTimestamp
        )
    }

    private fun setSelectedExercise(exerciseId: String) {
        _selectedLoggingExerciseId.value = exerciseId
        savedStateHandle[SELECTED_EXERCISE_KEY] = exerciseId
        currentExercise.set(exerciseId)
    }

    fun selectLoggingExercise(exerciseId: String) {
        setSelectedExercise(exerciseId)
        updateActiveSessionNotification(exerciseId)
    }

    fun addSet(
        exerciseId: String,
        reps: Int,
        weight: Float,
        note: String,
        timestamp: Long? = null,
        isWarmup: Boolean = false,
        durationSeconds: Int? = null
    ) {
        val exercise = getExerciseById(exerciseId)
        val isRepsOnly = exercise?.progressionMode == ProgressionMode.REPS_ONLY
        val setTimestamp = timestamp ?: System.currentTimeMillis()

        val currentProgression = getExerciseProgression(exerciseId)

        val targetRepsAtLog = if (isRepsOnly) {
            when (val suggestion = currentProgression.progressionSuggestion) {
                is ProgressionSuggestion.SingleMetric -> when (val reason = suggestion.reason) {
                    is MetricReason.Target -> reason.target
                    is MetricReason.Remaining -> reason.target
                    is MetricReason.GoalReached -> reason.nextTarget
                    is MetricReason.AtCeiling -> reason.ceiling
                    is MetricReason.FirstSession -> exercise.preferredTargetReps
                }
                else -> exercise.preferredTargetReps
            }
        } else {
            exercise?.preferredTargetReps
        }

        val newSetDb = buildLoggedSet(
            exerciseId = exerciseId,
            exercise = exercise,
            reps = reps,
            weight = weight,
            unit = settings.value.unitSystem,
            timestamp = setTimestamp,
            isWarmup = isWarmup,
            targetRepsAtLog = targetRepsAtLog,
            now = System.currentTimeMillis(),
            note = note,
            durationSeconds = durationSeconds
        )
        viewModelScope.launch(ioDispatcher) {
            setRepository.insert(newSetDb)
            updateActiveSessionNotification(
                exerciseId = exerciseId,
                isSetJustAdded = true,
                setTimestamp = setTimestamp,
                justAdded = newSetDb
            )
        }
    }
}
