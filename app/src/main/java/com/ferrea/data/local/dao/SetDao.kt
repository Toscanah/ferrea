package com.ferrea.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ferrea.data.local.entities.SetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SetDao {
    @Query("SELECT * FROM sets ORDER BY timestamp DESC")
    fun getAllSets(): Flow<List<SetEntity>>

    @Query("SELECT * FROM sets WHERE exerciseId = :exerciseId ORDER BY timestamp DESC")
    fun getSetsForExercise(exerciseId: String): Flow<List<SetEntity>>

    @Query("SELECT COUNT(*) FROM sets WHERE exerciseId = :exerciseId")
    suspend fun getSetCountForExercise(exerciseId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: SetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<SetEntity>)

    @Update
    suspend fun updateSet(set: SetEntity)

    @Delete
    suspend fun deleteSet(set: SetEntity)

    @Query("DELETE FROM sets WHERE id IN (:ids)")
    suspend fun deleteSetsByIds(ids: List<Long>)

    @Query("DELETE FROM sets WHERE exerciseId = :exerciseId AND timestamp >= :startTime AND timestamp <= :endTime")
    suspend fun deleteSetsByExerciseAndDay(exerciseId: String, startTime: Long, endTime: Long)

    @Query("DELETE FROM sets")
    suspend fun deleteAllSets()
}
