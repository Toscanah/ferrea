package com.ferrea.data.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The exercise selected on the Log screen, shared in memory so Stats > By exercise can open on
 * it. Not persisted: the Log screen restores its own selection after process death.
 */
@Singleton
class CurrentExerciseHolder @Inject constructor() {
    private val _exerciseId = MutableStateFlow<String?>(null)
    val exerciseId: StateFlow<String?> = _exerciseId.asStateFlow()

    /** Pass null (or "-1", the Log screen's "none") when no exercise is selected. */
    fun set(exerciseId: String?) {
        _exerciseId.value = exerciseId?.takeIf { it != "-1" && it.isNotEmpty() }
    }
}
