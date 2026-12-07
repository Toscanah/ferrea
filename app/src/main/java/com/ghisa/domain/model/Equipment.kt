package com.ghisa.domain.model

enum class Equipment {
    MACHINE, SMITH_MACHINE, DUMBBELL, BARBELL, EZ_BAR, KETTLEBELL, CABLE, RESISTANCE_BAND, BODYWEIGHT, OTHER
}

fun Equipment.displayLabel(): String = when (this) {
    Equipment.EZ_BAR -> "EZ bar"
    else -> name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}
