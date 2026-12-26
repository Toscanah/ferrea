package com.ferrea.feature.trend

import com.ferrea.domain.model.singleMetricUnit
import com.ferrea.domain.stats.TrainingDay
import java.time.LocalDate
import com.ferrea.domain.stats.trainingDays
import java.time.ZoneId
import java.time.LocalDateTime
import com.ferrea.domain.stats.StatsSummaryBuilder
import com.ferrea.domain.stats.isListedInProgress
import com.ferrea.data.session.CurrentExerciseHolder
import com.ferrea.data.session.StrengthRangeHolder
import kotlinx.coroutines.flow.map
import com.ferrea.data.local.datastore.AppStateStore
import com.ferrea.data.billing.BillingManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferrea.app.di.DefaultDispatcher
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.data.local.datastore.SettingsStore
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.progression.ExerciseProgressionCalculator
import com.ferrea.domain.progression.StrengthCurve
import com.ferrea.domain.progression.StrengthCurveEngine
import com.ferrea.domain.progression.StrengthRange
import com.ferrea.domain.progression.WorkoutEngine
import com.ferrea.domain.repository.ExerciseRepository
import com.ferrea.domain.repository.SetRepository
import com.ferrea.domain.units.fromKg
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

@HiltViewModel
class TrendViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val setRepository: SetRepository,
    private val settingsStore: SettingsStore,
    private val appStateStore: AppStateStore,
    billingManager: BillingManager,
    currentExercise: CurrentExerciseHolder,
    private val strengthRangeHolder: StrengthRangeHolder,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    /** True once the first real data has arrived, which tells it apart from the empty start values. */
    val isDataLoaded: StateFlow<Boolean> =
        combine(exerciseRepository.allExercises, setRepository.allSets) { _, _ -> true }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = false
            )

    val isSupporter: StateFlow<Boolean> = billingManager.isSupporter

    /** Starts true so the card cannot flash before the saved state loads. */
    val isSupportCardDismissed: StateFlow<Boolean> = appStateStore.state
        .map { it?.hasDismissedSupportCard != false }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    fun dismissSupportCard() {
        viewModelScope.launch {
            appStateStore.updateState { it.copy(hasDismissedSupportCard = true) }
        }
    }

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

    private val _userSelectedTrendExerciseId = MutableStateFlow<String?>(null)

    /** Today, which the strength curve and the lists count from; the screens keep it current past midnight. */
    private val today = MutableStateFlow(LocalDate.now())

    fun refreshToday(day: LocalDate) {
        today.value = day
    }

    val progressionByCategory: StateFlow<Map<ProgressionCategory, List<ExerciseProgression>>> =
        combine(allSets, allExercises, settings, today) { sets, exercises, appSettings, _ ->
            withContext(defaultDispatcher) {
                if (exercises.isEmpty()) return@withContext emptyMap()

                val byId = exercises.associateBy { it.id }
                val now = System.currentTimeMillis()

                sets.filter { !it.isWarmup }.groupBy { it.exerciseId }
                    .mapNotNull { (exerciseId, exerciseSets) ->
                        val exercise = byId[exerciseId] ?: return@mapNotNull null
                        val progression = ExerciseProgressionCalculator.calculate(
                            exercise, exerciseSets, appSettings, now, withTrendCategories = false
                        )
                        val lastLogged = exerciseSets.maxOf { it.timestamp }
                        if (!isListedInProgress(exercise, progression, lastLogged, now)) return@mapNotNull null
                        val effectiveCategory =
                            if (progression.category == ProgressionCategory.GOAL_REACHED) {
                                ProgressionCategory.READY_TO_OVERLOAD
                            } else {
                                progression.category
                            }
                        effectiveCategory to ExerciseProgression(exercise, progression)
                    }
                    .groupBy({ it.first }, { it.second })
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    val tonnageRanking: StateFlow<List<ExerciseTonnage>> =
        combine(allSets, allExercises, settings) { sets, exercises, appSettings ->
            withContext(defaultDispatcher) {
                if (exercises.isEmpty()) return@withContext emptyList()
                val byId = exercises.associateBy { it.id }
                val unit = appSettings.unitSystem

                sets.filter { !it.isWarmup }.groupBy { it.exerciseId }
                    .mapNotNull { (exerciseId, exerciseSets) ->
                        val exercise = byId[exerciseId] ?: return@mapNotNull null
                        // Reps-only and timed exercises have no weight, so they have no tonnage to rank.
                        if (exercise.singleMetricUnit() != null) return@mapNotNull null
                        val tonnageKg = WorkoutEngine.calculateTonnage(exerciseSets)
                        ExerciseTonnage(exercise, unit.fromKg(tonnageKg))
                    }
                    .sortedByDescending { it.totalTonnage }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        // A new selection on the Log screen takes over from a pick made here earlier.
        viewModelScope.launch {
            currentExercise.exerciseId.collect { _userSelectedTrendExerciseId.value = null }
        }
    }

    /**
     * By exercise shows, in order: the exercise picked here, the one selected on the Log screen,
     * the most recently logged one, then the most logged one.
     */
    val selectedTrendExerciseId: StateFlow<String?> = combine(
        _userSelectedTrendExerciseId,
        currentExercise.exerciseId,
        allExercises,
        allSets
    ) { userSelectedTrendId, logExerciseId, exercises, sets ->
        withContext(defaultDispatcher) {
            if (userSelectedTrendId != null) {
                return@withContext userSelectedTrendId
            }

            if (exercises.isEmpty()) {
                return@withContext null
            }

            if (logExerciseId != null && exercises.any { it.id == logExerciseId }) {
                return@withContext logExerciseId
            }

            sets.maxByOrNull { it.timestamp }?.exerciseId
                ?.takeIf { id -> exercises.any { it.id == id } }
                ?.let { return@withContext it }

            val mostFrequentExerciseId = sets
                .groupingBy { it.exerciseId }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key

            mostFrequentExerciseId ?: exercises.first().id
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    fun setTrendExercise(id: String) {
        _userSelectedTrendExerciseId.value = id
    }

    /**
     * Training days for the consistency grid: day -> exercises trained and targets cleared.
     * Judged as History does, each session as of its own end. Computed once, off the main thread.
     */
    val trainingDayStatus: StateFlow<Map<LocalDate, TrainingDay>> =
        combine(allSets, allExercises, settings) { sets, exercises, _ ->
            withContext(defaultDispatcher) {
                val byId = exercises.associateBy { it.id }
                val weightExercises = exercises.filter { it.singleMetricUnit() == null }.map { it.id }.toSet()
                trainingDays(
                    sets = sets.filter { it.exerciseId in byId },
                    zone = ZoneId.systemDefault(),
                    windowed = { it in weightExercises }
                ) { exerciseId, upTo, evaluationTime ->
                    ExerciseProgressionCalculator
                        .categoryAsOf(byId.getValue(exerciseId), upTo, settings.value, evaluationTime) ==
                        ProgressionCategory.GOAL_REACHED
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    /** The range picked on the strength card, shared with the screen behind it. */
    val strengthRange: StateFlow<StrengthRange> = strengthRangeHolder.range

    fun setStrengthRange(range: StrengthRange) {
        strengthRangeHolder.set(range)
    }

    /**
     * The strength curve, off the main thread. Null until it has been worked out from the saved data, which
     * is why it reads the repositories and not the flows above, with their empty start values.
     */
    val strength: StateFlow<StrengthResult?> =
        combine(
            setRepository.allSets,
            exerciseRepository.allExercises,
            settingsStore.settings,
            today
        ) { sets, exercises, appSettings, day ->
            withContext(defaultDispatcher) {
                StrengthResult(
                    StrengthCurveEngine.build(
                        sets = sets.filter { !it.isWarmup },
                        formulaModel = appSettings.formulaModel,
                        targetRepsByExercise = exercises.associate { it.id to it.preferredTargetReps },
                        today = day,
                        zone = ZoneId.systemDefault()
                    )
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    /** The Stats summary export as JSON, built off the main thread. Null when nothing is logged. */
    suspend fun buildStatsExport(): String? = withContext(defaultDispatcher) {
        val exercises = allExercises.value
        val sets = allSets.value
        if (sets.none { !it.isWarmup }) return@withContext null
        val appSettings = settings.value
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val summary = StatsSummaryBuilder.build(
            exercises = exercises,
            sets = sets,
            unit = appSettings.unitSystem,
            progressionOf = { getExerciseProgression(it.id, relativeTime = now, computeTrends = false) },
            plateauThreshold = appSettings.plateauThreshold,
            formula = appSettings.formulaModel,
            now = now,
            zone = zone
        )
        StatsExport.toJson(summary, LocalDateTime.now(zone))
    }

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
        val exerciseSets = overrideSets ?: allSets.value.filter { it.exerciseId == exerciseId }
        return ExerciseProgressionCalculator.calculate(
            exercise, exerciseSets, settings.value, relativeTime, withTrendCategories = computeTrends
        )
    }
}
