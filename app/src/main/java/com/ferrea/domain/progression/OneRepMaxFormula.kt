package com.ferrea.domain.progression

enum class OneRepMaxFormula(val displayName: String) {
    EPLEY("Epley"),
    BRZYCKI("Brzycki"),
    LANDER("Lander");

    companion object {
        fun fromString(value: String?): OneRepMaxFormula {
            if (value.isNullOrBlank()) return EPLEY
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true)
            } ?: EPLEY
        }
    }
}
