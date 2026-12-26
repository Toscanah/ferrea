package com.ferrea.domain.importer

import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.englishName

/**
 * Turns names from other apps into Ferrea's convention (equipment, variation, movement) and decides
 * whether an imported name is an exercise Ferrea already has.
 *
 * Other apps write "Bench Press (Barbell)"; Ferrea writes "Barbell Bench Press". Two names are the
 * same exercise when they use the same words in any order, with the equipment counted as a word.
 * Nothing is matched by similarity: a wrong match would put sets under the wrong exercise, while a
 * missed one only creates an extra exercise.
 */
object ExerciseNameMatcher {
    /** An imported name split into its movement and the equipment written in brackets. */
    data class Parts(val base: String, val equipment: Equipment?, val bracket: String?)

    private val bracketPattern = Regex("""^(.*?)\s*\(([^)]*)\)\s*$""")

    fun parts(rawName: String): Parts {
        val name = rawName.trim()
        val match = bracketPattern.matchEntire(name) ?: return Parts(name, null, null)
        val base = match.groupValues[1].trim()
        val bracket = match.groupValues[2].trim()
        return Parts(base = base, equipment = equipmentOf(bracket), bracket = bracket)
    }

    private fun equipmentOf(bracket: String): Equipment? {
        val text = bracket.lowercase()
        return when {
            "smith" in text -> Equipment.SMITH_MACHINE
            "barbell" in text -> Equipment.BARBELL
            "dumbbell" in text -> Equipment.DUMBBELL
            "kettlebell" in text -> Equipment.KETTLEBELL
            "cable" in text -> Equipment.CABLE
            "machine" in text -> Equipment.MACHINE
            "band" in text -> Equipment.RESISTANCE_BAND
            "ez" in text -> Equipment.EZ_BAR
            "bodyweight" in text || "body weight" in text -> Equipment.BODYWEIGHT
            else -> null
        }
    }

    private fun wordsOf(text: String): Set<String> =
        text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.toSet()

    /** The words that identify an imported exercise: its movement plus the equipment from the brackets. */
    fun matchKey(rawName: String): Set<String> {
        val parts = parts(rawName)
        // Bodyweight is the default for movements like pull-ups, so Ferrea does not put it in the name.
        val equipmentWords = when (val equipment = parts.equipment) {
            null -> parts.bracket?.let(::wordsOf).orEmpty()
            Equipment.BODYWEIGHT -> emptySet()
            else -> wordsOf(equipment.englishName())
        }
        return wordsOf(parts.base) + equipmentWords
    }

    /** The same key for a name that is already in Ferrea's own convention. */
    fun matchKeyOfExisting(name: String): Set<String> = wordsOf(name) - "bodyweight"

    /** Ferrea's name for an imported exercise: "Bench Press (Barbell)" becomes "Barbell Bench Press". */
    fun ferreaName(rawName: String): String {
        val parts = parts(rawName)
        val equipment = parts.equipment
        if (equipment == null || equipment == Equipment.BODYWEIGHT) return parts.base
        val label = equipment.englishName().split(' ').joinToString(" ") { word ->
            if (word.equals("ez", ignoreCase = true)) "EZ" else word.replaceFirstChar { it.uppercase() }
        }
        // "Barbell Row (Barbell)" is already clear without saying it twice.
        return if (wordsOf(parts.base).containsAll(wordsOf(label))) parts.base else "$label ${parts.base}"
    }

    fun equipmentFor(rawName: String): Equipment = parts(rawName).equipment ?: Equipment.OTHER

    /**
     * A best guess at the muscle group from the movement's name, Other when nothing fits. The user can
     * change it in the library. Order matters: "leg raise" is core and "upright row" is shoulders.
     */
    fun categoryFor(rawName: String): Category {
        val name = parts(rawName).base.lowercase()
        fun has(vararg words: String) = words.any { it in name }
        return when {
            has("crunch", "plank", "sit up", "sit-up", "leg raise", "ab wheel", "russian twist", "woodchop", "knee raise") -> Category.CORE
            has("romanian", "squat", "lunge", "leg press", "leg curl", "leg extension", "calf", "glute", "hip thrust", "hamstring", "step up") -> Category.LEGS
            has("curl", "tricep", "bicep", "skull", "pushdown", "hammer") -> Category.ARMS
            has("shoulder", "overhead", "lateral raise", "front raise", "rear delt", "face pull", "arnold", "military", "upright row") -> Category.SHOULDERS
            has("bench", "chest", "fly", "flye", "pec ", "pec-", "push up", "push-up", "pushup") -> Category.CHEST
            has("row", "pulldown", "pull up", "pull-up", "pullup", "chin up", "chin-up", "deadlift", "lat ", "back extension", "shrug") -> Category.BACK
            else -> Category.OTHER
        }
    }
}
