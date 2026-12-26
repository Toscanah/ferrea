package com.ferrea.core.designsystem

import androidx.compose.ui.unit.dp

/** Space at the end of every scrolling screen, so the last item never sits against the edge. */
object ScreenPadding {
    /** Between the last item and the bottom edge (the gesture bar or bottom bar, when there is one). */
    val ListBottom = AppSpacing.Lg

    /** Extra room when a floating action button covers the corner: its 56dp height plus 16dp margin. */
    val FabClearance = 72.dp

    /** Between two sections: from the last row of one to the title of the next. */
    val SectionGap = AppSpacing.Xxl

    /** Between a section title and its first row. */
    val HeaderToContent = AppSpacing.Sm

    /** Above and below an empty-state placeholder inside a list. */
    val PlaceholderVertical = AppSpacing.Xxl
}
