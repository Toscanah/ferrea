package com.ghisa.feature.trend

import com.ghisa.domain.model.progression.ProgressionCategory
import java.time.LocalDate

sealed interface DashboardAction {
    /** Opens that day in History. */
    data class OpenHistoryDay(val date: LocalDate) : DashboardAction
    data class OpenProgressionDetail(val category: ProgressionCategory) : DashboardAction
    data object OpenTonnageDetail : DashboardAction
    data object OpenStrengthDetail : DashboardAction
    data object OpenSupport : DashboardAction
}