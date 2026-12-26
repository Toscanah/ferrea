package com.ferrea.data.repository

import com.ferrea.data.local.dao.SetDao
import com.ferrea.data.local.mappers.toDomain
import com.ferrea.data.local.mappers.toEntity
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.repository.SetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SetRepositoryImpl @Inject constructor(
    private val setDao: SetDao
) : SetRepository {
    override val allSets: Flow<List<ExerciseSet>> = setDao.getAllSets().map { entities ->
        entities.map { it.toDomain() }
    }

    override fun getSetsForExercise(exerciseId: String): Flow<List<ExerciseSet>> {
        return setDao.getSetsForExercise(exerciseId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getSetCountForExercise(exerciseId: String): Int {
        return setDao.getSetCountForExercise(exerciseId)
    }

    override suspend fun insert(set: ExerciseSet) {
        setDao.insertSet(set.toEntity())
    }

    override suspend fun insertSets(sets: List<ExerciseSet>) {
        setDao.insertSets(sets.map { it.toEntity() })
    }

    override suspend fun update(set: ExerciseSet) {
        setDao.updateSet(set.toEntity())
    }

    override suspend fun delete(set: ExerciseSet) {
        setDao.deleteSet(set.toEntity())
    }

    override suspend fun deleteSetsByIds(ids: List<Long>) {
        setDao.deleteSetsByIds(ids)
    }

    override suspend fun deleteSetsByExerciseAndDay(exerciseId: String, startTime: Long, endTime: Long) {
        setDao.deleteSetsByExerciseAndDay(exerciseId, startTime, endTime)
    }

    override suspend fun deleteAllSets() {
        setDao.deleteAllSets()
    }
}
