package com.ferrea.domain.model

import java.io.Serializable

data class ExerciseSet(
    val id: Long = 0,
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
) : Serializable
