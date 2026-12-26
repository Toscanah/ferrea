package com.ferrea.domain.model.backup

import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.repository.CURRENT_EXPORT_FORMAT_VERSION
import kotlinx.serialization.Serializable

@Serializable
data class BackupExportDto(
    val formatVersion: Int = CURRENT_EXPORT_FORMAT_VERSION,
    val weightUnit: String = "kg",
    val exportedAt: Long = System.currentTimeMillis(),
    val exercises: List<BackupExerciseDto> = emptyList(),
    val sets: List<BackupSetDto> = emptyList()
)

@Serializable
data class BackupExerciseDto(
    val id: String = "",
    val name: String = "Imported exercise",
    val category: String = Category.OTHER.name,
    val equipment: String = Equipment.OTHER.name,
    val preferredTargetReps: Int = 8,
    val weightStepKg: Double = 2.5,
    val weightStepLb: Double = 5.0,
    val stepTiersKg: List<BackupStepTierDto>? = null,
    val stepTiersLb: List<BackupStepTierDto>? = null,
    val progressionMode: String = ProgressionMode.WEIGHT_REPS.name,
    val repsCeiling: Int? = null,
    val durationCeilingSeconds: Int? = null,
    val plannedSets: Int? = null,
    val isUserEdited: Boolean = true,
    val isArchived: Boolean = false
)

@Serializable
data class BackupStepTierDto(
    val from: Double = 0.0,
    val step: Double = 0.0
)

@Serializable
data class BackupSetDto(
    val exerciseId: String = "",
    val reps: Int = 0,
    val weight: Double = 0.0,
    val note: String = "",
    val timestamp: Long = 0L,
    val targetRepsAtLog: Int? = null,
    val stepKgAtLog: Double? = null,
    val stepLbAtLog: Double? = null,
    val plannedSetsAtLog: Int? = null,
    val isWarmup: Boolean = false,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
    /** Seconds held, for sets of a timed exercise. Absent in older backups and for other sets. */
    val durationSeconds: Int? = null
)
