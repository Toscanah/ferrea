package com.ferrea.core.validation

object InputValidation {
    fun validateRepsInput(newValue: String): String? {
        val filtered = newValue.replace(Regex("[^0-9]"), "")
        if (filtered.length <= 2) {
            return filtered
        }
        return null
    }

    /** Seconds of a hold: digits only, up to three of them. */
    fun validateSecondsInput(newValue: String): String? {
        val filtered = newValue.replace(Regex("[^0-9]"), "")
        return if (filtered.length <= 3) filtered else null
    }

    fun validateWeightInput(newValue: String): String? {
        val filtered = newValue.replace(',', '.').replace(Regex("[^0-9.]"), "")
        if (filtered.matches(Regex("^\\d{0,3}(\\.\\d{0,3})?$"))) {
            return filtered
        }
        return null
    }
}

fun parseDecimalInput(text: String): Float? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val normalized = trimmed.replace(',', '.')
    return normalized.toFloatOrNull()
}
