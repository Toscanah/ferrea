package com.ferrea.data.session

import com.ferrea.domain.progression.StrengthRange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The range picked on the strength card, shared in memory so the card on Stats and the screen behind it
 * show the same one. Not persisted: a fresh start shows all of it.
 */
@Singleton
class StrengthRangeHolder @Inject constructor() {
    private val _range = MutableStateFlow(StrengthRange.ALL)
    val range: StateFlow<StrengthRange> = _range.asStateFlow()

    fun set(range: StrengthRange) {
        _range.value = range
    }
}
