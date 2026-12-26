package com.ferrea.domain.model

import com.ferrea.domain.text.Words
import com.ferrea.domain.text.Phrase

enum class Equipment {
    MACHINE, SMITH_MACHINE, DUMBBELL, BARBELL, EZ_BAR, KETTLEBELL, CABLE, RESISTANCE_BAND, BODYWEIGHT, OTHER
}

/** The word used inside exercise names, which stay in English: the Strong import builds them. */
fun Equipment.englishName(): String = when (this) {
    Equipment.EZ_BAR -> "EZ bar"
    else -> name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

/** The name shown on screen, in the app language. */
fun Equipment.displayLabel(): String = Words(
    when (this) {
        Equipment.MACHINE -> Phrase.EQUIPMENT_MACHINE
        Equipment.SMITH_MACHINE -> Phrase.EQUIPMENT_SMITH_MACHINE
        Equipment.DUMBBELL -> Phrase.EQUIPMENT_DUMBBELL
        Equipment.BARBELL -> Phrase.EQUIPMENT_BARBELL
        Equipment.EZ_BAR -> Phrase.EQUIPMENT_EZ_BAR
        Equipment.KETTLEBELL -> Phrase.EQUIPMENT_KETTLEBELL
        Equipment.CABLE -> Phrase.EQUIPMENT_CABLE
        Equipment.RESISTANCE_BAND -> Phrase.EQUIPMENT_RESISTANCE_BAND
        Equipment.BODYWEIGHT -> Phrase.EQUIPMENT_BODYWEIGHT
        Equipment.OTHER -> Phrase.EQUIPMENT_OTHER
    }
)
