package com.ferrea.data.repository

import com.ferrea.data.local.dao.ExerciseDao
import com.ferrea.data.local.mappers.toDomain
import com.ferrea.data.local.mappers.toEntity
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.repository.ExerciseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseRepositoryImpl @Inject constructor(
    private val exerciseDao: ExerciseDao
) : ExerciseRepository {
    override val allExercises: Flow<List<Exercise>> = exerciseDao.getAllExercises().map { entities ->
        entities.map { it.toDomain() }
    }

    override val activeExercises: Flow<List<Exercise>> = exerciseDao.getActiveExercises().map { entities ->
        entities.map { it.toDomain() }
    }

    override suspend fun insert(exercise: Exercise) {
        exerciseDao.insertExercise(exercise.toEntity())
    }

    override suspend fun update(exercise: Exercise) {
        exerciseDao.updateExercise(exercise.toEntity())
    }

    override suspend fun archive(id: String) {
        exerciseDao.archiveExercise(id)
    }

    override suspend fun deleteExercise(id: String) {
        exerciseDao.deleteExerciseById(id)
    }

    override suspend fun getExerciseById(id: String): Exercise? {
        return exerciseDao.getExerciseById(id)?.toDomain()
    }

    override suspend fun getAllExerciseIds(): Set<String> {
        return exerciseDao.getAllExerciseIds().toSet()
    }
}
