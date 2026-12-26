package com.ferrea.domain.units

import com.ferrea.domain.model.Exercise
import java.math.BigDecimal
import java.math.RoundingMode

enum class UnitSystem { METRIC, IMPERIAL }

const val KG_PER_LB = 0.45359237

fun UnitSystem.label(): String = when (this) {
    UnitSystem.METRIC -> "kg"
    UnitSystem.IMPERIAL -> "lb"
}

fun UnitSystem.fromKg(kg: Float): Float = when (this) {
    UnitSystem.METRIC -> kg
    UnitSystem.IMPERIAL -> {
        val lbs = kg.toDouble() / KG_PER_LB
        BigDecimal.valueOf(lbs)
            .setScale(2, RoundingMode.HALF_UP)
            .toFloat()
    }
}

fun UnitSystem.toKg(value: Float): Float = when (this) {
    UnitSystem.METRIC -> value
    UnitSystem.IMPERIAL -> (value.toDouble() * KG_PER_LB).toFloat()
}

fun Exercise.stepFor(unit: UnitSystem): Float = when (unit) {
    UnitSystem.METRIC -> weightStepKg
    UnitSystem.IMPERIAL -> weightStepLb
}
