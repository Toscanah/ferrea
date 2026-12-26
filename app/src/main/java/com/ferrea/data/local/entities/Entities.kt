package com.ferrea.data.local.entities

import androidx.room.*
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.StepTier
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val preferredTargetReps: Int,
    @ColumnInfo(name = "weightStep") val weightStepKg: Float = 2.5f,
    val weightStepLb: Float = 5.0f,
    val stepTiersKg: List<StepTier>? = null,
    val stepTiersLb: List<StepTier>? = null,
    val progressionMode: ProgressionMode = ProgressionMode.WEIGHT_REPS,
    val repsCeiling: Int? = null,
    /** Ceiling in seconds for a timed exercise. NULL means the default. Separate from [repsCeiling]. */
    val durationCeilingSeconds: Int? = null,
    val plannedSets: Int? = null,
    val category: Category,
    val equipment: Equipment,
    val isUserEdited: Boolean = false,
    val isArchived: Boolean = false
)

@Entity(
    tableName = "sets",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["exerciseId"])]
)
data class SetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: String,
    val reps: Int,
    val weight: Float,
    val note: String,
    val timestamp: Long,
    /**
     * The exercise's target reps at the moment this set was logged.
     * NULL means unknown (row predates this field or was imported from an old backup).
     */
    val targetRepsAtLog: Int? = null,
    /**
     * The step in effect at that set's weight (stepUp of the exercise's kg scale at the set's kg weight) when logged.
     * Stored directly as equipment configuration (never converted).
     * NULL means unknown (row predates this field or was imported from an old backup).
     */
    val stepKgAtLog: Float? = null,
    /**
     * The step in effect at that set's weight (stepUp of the exercise's lb scale at the set's weight converted to lb) when logged.
     * Stored directly as equipment configuration (never converted).
     * NULL means unknown (row predates this field or was imported from an old backup).
     */
    val stepLbAtLog: Float? = null,
    /**
     * Snapshot of the exercise's plannedSets when the set was logged.
     * NULL means unknown or none.
     */
    val plannedSetsAtLog: Int? = null,
    /**
     * Whether this set is a warm-up set.
     */
    val isWarmup: Boolean = false,
    /**
     * Epoch millis timestamp of when this set row was inserted into the database.
     * NULL means unknown (row predates this field or was imported from an old backup).
     */
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * Epoch millis timestamp of when this set row was last edited/updated.
     * Equal to createdAt on insert, refreshed whenever the set is edited.
     */
    val updatedAt: Long = System.currentTimeMillis(),
    /**
     * How long the hold lasted, for sets of a timed exercise. NULL for every other set.
     * A timed set stores 0 in [reps] and [weight].
     */
    val durationSeconds: Int? = null
)
