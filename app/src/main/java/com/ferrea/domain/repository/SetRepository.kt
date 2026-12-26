package com.ferrea.domain.repository

import com.ferrea.domain.model.ExerciseSet
import kotlinx.coroutines.flow.Flow

interface SetRepository {
    val allSets: Flow<List<ExerciseSet>>

    fun getSetsForExercise(exerciseId: String): Flow<List<ExerciseSet>>
    suspend fun getSetCountForExercise(exerciseId: String): Int
    suspend fun insert(set: ExerciseSet)
    suspend fun insertSets(sets: List<ExerciseSet>)
    suspend fun update(set: ExerciseSet)
    suspend fun delete(set: ExerciseSet)
    suspend fun deleteSetsByIds(ids: List<Long>)
    suspend fun deleteSetsByExerciseAndDay(exerciseId: String, startTime: Long, endTime: Long)
    suspend fun deleteAllSets()
}
