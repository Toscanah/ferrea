package com.ferrea.feature.exercise.archived

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.data.local.datastore.SettingsStore
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ArchivedExercisesState(
    val searchQuery: String = "",
    val collapsedCategories: Set<Category> = emptySet(),
    val selectedIdToUnarchive: String? = null
)

@HiltViewModel
class ArchivedExercisesViewModel @Inject constructor(
    private val repository: ExerciseRepository,
    settingsStore: SettingsStore
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsStore.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings()
    )

    val archivedExercises: StateFlow<List<Exercise>> = repository.allExercises.map { list ->
        list.filter { it.isArchived }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _state = MutableStateFlow(ArchivedExercisesState())
    val state: StateFlow<ArchivedExercisesState> = _state.asStateFlow()

    fun setSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
    }

    fun toggleCategory(category: Category) {
        val collapsed = _state.value.collapsedCategories
        _state.value = _state.value.copy(
            collapsedCategories = if (category in collapsed) collapsed - category else collapsed + category
        )
    }

    fun selectForUnarchive(id: String?) {
        _state.value = _state.value.copy(selectedIdToUnarchive = id)
    }

    fun unarchive(id: String) {
        viewModelScope.launch {
            val exercise = repository.getExerciseById(id)
            if (exercise != null) {
                repository.update(exercise.copy(isArchived = false))
            }
        }
    }

    fun deleteExercise(id: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteExercise(id)
            onDeleted()
        }
    }
}
