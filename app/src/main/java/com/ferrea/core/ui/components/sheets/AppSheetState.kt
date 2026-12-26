package com.ferrea.core.ui.components.sheets

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable

/**
 * The state of a modal bottom sheet. It replaces the deprecated `rememberModalBottomSheetState`: the
 * sheet starts hidden and opens to its full height, or may also rest half open when
 * [skipPartiallyExpanded] is false. Every modal sheet gets its state here, so the library's sheet
 * state API is used in this one place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberAppSheetState(
    skipPartiallyExpanded: Boolean = true,
    confirmValueChange: (SheetValue) -> Boolean = { true }
): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = if (skipPartiallyExpanded) {
        setOf(SheetValue.Hidden, SheetValue.Expanded)
    } else {
        setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded)
    },
    confirmValueChange = confirmValueChange
)
