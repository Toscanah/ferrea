package com.ferrea.domain.repository

import com.ferrea.domain.model.Exercise
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    val allExercises: Flow<List<Exercise>>
    val activeExercises: Flow<List<Exercise>>

    suspend fun insert(exercise: Exercise)
    suspend fun update(exercise: Exercise)
    suspend fun archive(id: String)
    suspend fun deleteExercise(id: String)
    suspend fun getExerciseById(id: String): Exercise?
    suspend fun getAllExerciseIds(): Set<String>
}
