package com.ferrea.feature.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferrea.core.validation.parseDecimalInput
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.data.local.datastore.SettingsStore
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.DEFAULT_DURATION_CEILING_SECONDS
import com.ferrea.domain.model.DEFAULT_REPS_CEILING
import com.ferrea.domain.model.MAX_DURATION_CEILING_SECONDS
import com.ferrea.domain.model.MIN_DURATION_CEILING_SECONDS
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.StepTier
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.repository.ExerciseRepository
import com.ferrea.domain.repository.SetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.ferrea.R
import com.ferrea.core.locale.appString

data class ExerciseLibraryState(
    val searchQuery: String = "",
    val selectedCategory: Category? = null,
    val collapsedCategories: Set<Category> = emptySet(),
)

data class StepTierFormState(
    val from: String = "",
    val step: String = "",
    val fromError: String? = null,
    val stepError: String? = null
)

data class ExerciseFormState(
    val name: String = "",
    val category: Category = Category.OTHER,
    val equipment: Equipment = Equipment.OTHER,
    val targetReps: String = "8",
    val weightStep: String = "2.5",
    val tiers: List<StepTierFormState> = emptyList(),
    val mode: ProgressionMode = ProgressionMode.WEIGHT_REPS,
    val repsCeiling: String = "20",
    /** Ceiling of a timed exercise, in seconds. */
    val durationCeiling: String = DEFAULT_DURATION_CEILING_SECONDS.toString(),
    val plannedSets: String = "",
    val hasExistingSets: Boolean = false,
    val nameError: String? = null,
    val targetRepsError: String? = null,
    val weightStepError: String? = null,
    val repsCeilingError: String? = null,
    val durationCeilingError: String? = null,
    val plannedSetsError: String? = null,
) {
    val isRepsOnly: Boolean get() = mode == ProgressionMode.REPS_ONLY
    val isTimed: Boolean get() = mode == ProgressionMode.TIMED
}

@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val repository: ExerciseRepository,
    private val setRepository: SetRepository,
    private val settingsStore: SettingsStore
) : ViewModel() {
    val settings: StateFlow<AppSettings> = settingsStore.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings()
    )

    val exercises: StateFlow<List<Exercise>> = repository.activeExercises.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    private val _libraryState = MutableStateFlow(ExerciseLibraryState())
    val libraryState: StateFlow<ExerciseLibraryState> = _libraryState.asStateFlow()

    private val _formState = MutableStateFlow(ExerciseFormState())
    val formState: StateFlow<ExerciseFormState> = _formState.asStateFlow()

    fun setSearchQuery(query: String) {
        _libraryState.value = _libraryState.value.copy(searchQuery = query)
    }

    fun setCategory(category: Category?) {
        _libraryState.value = _libraryState.value.copy(selectedCategory = category)
    }

    fun toggleCategory(category: Category) {
        val collapsed = _libraryState.value.collapsedCategories
        _libraryState.value = _libraryState.value.copy(
            collapsedCategories = if (category in collapsed) collapsed - category else collapsed + category
        )
    }

    suspend fun getExercise(id: String): Exercise? = repository.getExerciseById(id)

    fun loadExercise(exercise: Exercise?, unitSystem: UnitSystem = UnitSystem.METRIC) {
        val initialForm = exercise?.let { ex ->
            val rawTiers = when (unitSystem) {
                UnitSystem.METRIC -> ex.stepTiersKg
                UnitSystem.IMPERIAL -> ex.stepTiersLb
            }
            ExerciseFormState(
                name = ex.name,
                category = ex.category,
                equipment = ex.equipment,
                targetReps = ex.preferredTargetReps.toString(),
                weightStep = when (unitSystem) {
                    UnitSystem.METRIC -> WorkoutMathEngine.formatWeightInput(ex.weightStepKg)
                    UnitSystem.IMPERIAL -> WorkoutMathEngine.formatWeightInput(ex.weightStepLb)
                },
                tiers = rawTiers?.map { tier ->
                    StepTierFormState(
                        from = WorkoutMathEngine.formatWeightInput(tier.from),
                        step = WorkoutMathEngine.formatWeightInput(tier.step)
                    )
                } ?: emptyList(),
                mode = ex.progressionMode,
                repsCeiling = ex.repsCeiling?.toString() ?: "20",
                durationCeiling = (ex.durationCeilingSeconds ?: DEFAULT_DURATION_CEILING_SECONDS).toString(),
                plannedSets = ex.plannedSets?.toString() ?: ""
            )
        } ?: ExerciseFormState(
            weightStep = if (unitSystem == UnitSystem.METRIC) "2.5" else "5.0"
        )
        _formState.value = initialForm

        if (exercise != null) {
            viewModelScope.launch {
                val setCount = setRepository.getSetCountForExercise(exercise.id)
                if (setCount > 0) {
                    _formState.value = _formState.value.copy(hasExistingSets = true)
                }
            }
        }
    }

    fun updateName(value: String) { _formState.value = _formState.value.copy(name = value, nameError = null) }
    fun updateCategory(value: Category) { _formState.value = _formState.value.copy(category = value) }
    fun updateEquipment(value: Equipment) { _formState.value = _formState.value.copy(equipment = value) }
    fun updateTargetReps(value: String) { _formState.value = _formState.value.copy(targetReps = value, targetRepsError = null) }
    fun updateWeightStep(value: String) { _formState.value = _formState.value.copy(weightStep = value, weightStepError = null) }
    fun updateMode(value: ProgressionMode) { _formState.value = _formState.value.copy(mode = value) }
    fun updateDurationCeiling(value: String) { _formState.value = _formState.value.copy(durationCeiling = value, durationCeilingError = null) }
    fun updateRepsCeiling(value: String) { _formState.value = _formState.value.copy(repsCeiling = value, repsCeilingError = null) }
    fun updatePlannedSets(value: String) { _formState.value = _formState.value.copy(plannedSets = value, plannedSetsError = null) }

    fun addTier() {
        val current = _formState.value.tiers
        if (current.size >= 3) return
        _formState.value = _formState.value.copy(tiers = current + StepTierFormState())
    }

    fun removeTier(index: Int) {
        val current = _formState.value.tiers.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _formState.value = _formState.value.copy(tiers = current)
        }
    }

    fun updateTierFrom(index: Int, value: String) {
        val current = _formState.value.tiers.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(from = value, fromError = null)
            _formState.value = _formState.value.copy(tiers = current)
        }
    }

    fun updateTierStep(index: Int, value: String) {
        val current = _formState.value.tiers.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(step = value, stepError = null)
            _formState.value = _formState.value.copy(tiers = current)
        }
    }

    fun save(id: String?, unitSystem: UnitSystem, onSaved: () -> Unit) {
        val state = _formState.value
        val name = state.name.trim()

        val plannedSetsVal = state.plannedSets.toIntOrNull()
        val plannedSetsErr = if (state.plannedSets.isNotEmpty() && (plannedSetsVal == null || plannedSetsVal !in 1..10)) {
            appString(R.string.error_range, 1, 10)
        } else null

        if (state.isTimed) {
            val ceilingVal = state.durationCeiling.toIntOrNull()
            val ceilingErr = if (ceilingVal == null || ceilingVal !in MIN_DURATION_CEILING_SECONDS..MAX_DURATION_CEILING_SECONDS) {
                appString(R.string.error_range_seconds, MIN_DURATION_CEILING_SECONDS, MAX_DURATION_CEILING_SECONDS)
            } else null
            val nameErr = if (name.isEmpty()) appString(R.string.error_name) else null

            _formState.value = state.copy(
                nameError = nameErr,
                durationCeilingError = ceilingErr,
                plannedSetsError = plannedSetsErr
            )

            if (nameErr != null || ceilingErr != null || plannedSetsErr != null) return

            viewModelScope.launch {
                val existing = id?.let { repository.getExerciseById(it) }
                val exercise = Exercise(
                    id = id ?: UUID.randomUUID().toString(),
                    name = name,
                    category = state.category,
                    equipment = state.equipment,
                    // A hold has no target reps; 1 keeps the column valid.
                    preferredTargetReps = existing?.preferredTargetReps ?: 1,
                    weightStepKg = existing?.weightStepKg ?: 0f,
                    weightStepLb = existing?.weightStepLb ?: 0f,
                    stepTiersKg = existing?.stepTiersKg,
                    stepTiersLb = existing?.stepTiersLb,
                    progressionMode = ProgressionMode.TIMED,
                    repsCeiling = existing?.repsCeiling,
                    durationCeilingSeconds = ceilingVal,
                    plannedSets = plannedSetsVal,
                    isUserEdited = true,
                    isArchived = existing?.isArchived ?: false,
                )
                if (existing == null) repository.insert(exercise) else repository.update(exercise)
                onSaved()
            }
            return
        }

        if (state.isRepsOnly) {
            val ceilingVal = state.repsCeiling.toIntOrNull()
            val ceilingErr = if (state.repsCeiling.isNotEmpty() && (ceilingVal == null || ceilingVal !in 5..100)) {
                appString(R.string.error_range, 5, 100)
            } else null

            val nameErr = if (name.isEmpty()) appString(R.string.error_name) else null

            _formState.value = state.copy(
                nameError = nameErr,
                repsCeilingError = ceilingErr,
                plannedSetsError = plannedSetsErr
            )

            if (nameErr != null || ceilingErr != null || plannedSetsErr != null) return

            val ceiling = state.repsCeiling.toIntOrNull() ?: DEFAULT_REPS_CEILING

            viewModelScope.launch {
                val existing = id?.let { repository.getExerciseById(it) }
                val exercise = Exercise(
                    id = id ?: UUID.randomUUID().toString(),
                    name = name,
                    category = state.category,
                    equipment = state.equipment,
                    preferredTargetReps = existing?.preferredTargetReps ?: 8,
                    weightStepKg = existing?.weightStepKg ?: 2.5f,
                    weightStepLb = existing?.weightStepLb ?: 5.0f,
                    stepTiersKg = existing?.stepTiersKg,
                    stepTiersLb = existing?.stepTiersLb,
                    progressionMode = ProgressionMode.REPS_ONLY,
                    repsCeiling = ceiling,
                    durationCeilingSeconds = existing?.durationCeilingSeconds,
                    plannedSets = plannedSetsVal,
                    isUserEdited = true,
                    isArchived = existing?.isArchived ?: false,
                )
                if (existing == null) repository.insert(exercise) else repository.update(exercise)
                onSaved()
            }
            return
        }

        val reps = state.targetReps.toIntOrNull()
        val step = parseDecimalInput(state.weightStep)

        val nameErr = if (name.isEmpty()) appString(R.string.error_name) else null
        val repsErr = if (reps == null || reps <= 0) appString(R.string.error_reps) else null
        val stepErr = if (step == null || step <= 0f) appString(R.string.error_weight_step) else null

        val validatedTiers = state.tiers.mapIndexed { idx, tierForm ->
            val fromVal = parseDecimalInput(tierForm.from)
            val stepVal = parseDecimalInput(tierForm.step)

            var fErr: String? = null
            var sErr: String? = null

            if (fromVal == null || fromVal <= 0f) {
                fErr = appString(R.string.error_weight)
            }
            if (stepVal == null || stepVal <= 0f) {
                sErr = appString(R.string.error_step)
            }

            if (fromVal != null && fromVal > 0f) {
                val duplicates = state.tiers.filterIndexed { i, other ->
                    i != idx && parseDecimalInput(other.from) == fromVal
                }
                if (duplicates.isNotEmpty()) {
                    fErr = appString(R.string.error_duplicate_threshold)
                }
            }

            tierForm.copy(fromError = fErr, stepError = sErr)
        }

        val hasTierError = validatedTiers.any { it.fromError != null || it.stepError != null }

        _formState.value = state.copy(
            nameError = nameErr,
            targetRepsError = repsErr,
            weightStepError = stepErr,
            plannedSetsError = plannedSetsErr,
            tiers = validatedTiers
        )

        if (nameErr != null || repsErr != null || stepErr != null || hasTierError || plannedSetsErr != null) return

        viewModelScope.launch {
            val existing = id?.let { repository.getExerciseById(it) }
            val (kgStep, lbStep) = if (existing == null) {
                when (unitSystem) {
                    UnitSystem.METRIC -> {
                        val kg = step!!
                        val lb = if (kg <= 0f) 0f else maxOf(2.5f, kotlin.math.round(kg * 2.20462f / 2.5f) * 2.5f)
                        kg to lb
                    }
                    UnitSystem.IMPERIAL -> {
                        val lb = step!!
                        val kg = if (lb <= 0f) 0f else maxOf(0.5f, kotlin.math.round(lb * 0.45359237f / 0.5f) * 0.5f)
                        kg to lb
                    }
                }
            } else {
                when (unitSystem) {
                    UnitSystem.METRIC -> step!! to existing.weightStepLb
                    UnitSystem.IMPERIAL -> existing.weightStepKg to step!!
                }
            }

            val parsedTiers = validatedTiers.map {
                StepTier(it.from.toFloat(), it.step.toFloat())
            }.sortedBy { it.from }.takeIf { it.isNotEmpty() }

            val (tiersKg, tiersLb) = when (unitSystem) {
                UnitSystem.METRIC -> parsedTiers to existing?.stepTiersLb
                UnitSystem.IMPERIAL -> existing?.stepTiersKg to parsedTiers
            }

            val exercise = Exercise(
                id = id ?: UUID.randomUUID().toString(),
                name = name,
                category = state.category,
                equipment = state.equipment,
                preferredTargetReps = reps!!,
                weightStepKg = kgStep,
                weightStepLb = lbStep,
                stepTiersKg = tiersKg,
                stepTiersLb = tiersLb,
                progressionMode = ProgressionMode.WEIGHT_REPS,
                repsCeiling = null,
                durationCeilingSeconds = existing?.durationCeilingSeconds,
                plannedSets = plannedSetsVal,
                isUserEdited = true,
                isArchived = existing?.isArchived ?: false,
            )
            if (existing == null) repository.insert(exercise) else repository.update(exercise)
            onSaved()
        }
    }

    fun archive(id: String, onArchived: () -> Unit) {
        viewModelScope.launch {
            repository.archive(id)
            onArchived()
        }
    }

    fun unarchive(id: String) {
        viewModelScope.launch {
            repository.getExerciseById(id)?.let { repository.update(it.copy(isArchived = false)) }
        }
    }

    fun deleteExercise(id: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteExercise(id)
            onDeleted()
        }
    }
}
