package com.ferrea.data.local.mappers

import com.ferrea.data.local.entities.ExerciseEntity
import com.ferrea.data.local.entities.SetEntity
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet

fun ExerciseEntity.toDomain(): Exercise {
    return Exercise(
        id = id,
        name = name,
        category = category,
        equipment = equipment,
        preferredTargetReps = preferredTargetReps,
        weightStepKg = weightStepKg,
        weightStepLb = weightStepLb,
        stepTiersKg = stepTiersKg,
        stepTiersLb = stepTiersLb,
        progressionMode = progressionMode,
        repsCeiling = repsCeiling,
        durationCeilingSeconds = durationCeilingSeconds,
        plannedSets = plannedSets,
        isUserEdited = isUserEdited,
        isArchived = isArchived
    )
}

fun Exercise.toEntity(): ExerciseEntity {
    return ExerciseEntity(
        id = id,
        name = name,
        category = category,
        equipment = equipment,
        preferredTargetReps = preferredTargetReps,
        weightStepKg = weightStepKg,
        weightStepLb = weightStepLb,
        stepTiersKg = stepTiersKg,
        stepTiersLb = stepTiersLb,
        progressionMode = progressionMode,
        repsCeiling = repsCeiling,
        durationCeilingSeconds = durationCeilingSeconds,
        plannedSets = plannedSets,
        isUserEdited = isUserEdited,
        isArchived = isArchived
    )
}

fun SetEntity.toDomain(): ExerciseSet {
    return ExerciseSet(
        id = id,
        exerciseId = exerciseId,
        reps = reps,
        weight = weight,
        note = note,
        timestamp = timestamp,
        targetRepsAtLog = targetRepsAtLog,
        stepKgAtLog = stepKgAtLog,
        stepLbAtLog = stepLbAtLog,
        plannedSetsAtLog = plannedSetsAtLog,
        isWarmup = isWarmup,
        createdAt = createdAt,
        updatedAt = updatedAt,
        durationSeconds = durationSeconds
    )
}

fun ExerciseSet.toEntity(): SetEntity {
    return SetEntity(
        id = id,
        exerciseId = exerciseId,
        reps = reps,
        weight = weight,
        note = note,
        timestamp = timestamp,
        targetRepsAtLog = targetRepsAtLog,
        stepKgAtLog = stepKgAtLog,
        stepLbAtLog = stepLbAtLog,
        plannedSetsAtLog = plannedSetsAtLog,
        isWarmup = isWarmup,
        createdAt = createdAt,
        updatedAt = updatedAt,
        durationSeconds = durationSeconds
    )
}
