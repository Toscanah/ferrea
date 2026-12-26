package com.ferrea.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ferrea.data.local.database.AppDatabase
import com.ferrea.data.local.entities.ExerciseEntity
import com.ferrea.data.local.entities.SetEntity
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomTransactionRunnerTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun failureInsideTransactionRestoresDeletedSets() = runBlocking {
        db.exerciseDao().insertExercise(
            ExerciseEntity(
                id = "ex1",
                name = "Bench",
                preferredTargetReps = 8,
                category = Category.CHEST,
                equipment = Equipment.BARBELL
            )
        )
        db.setDao().insertSet(
            SetEntity(exerciseId = "ex1", reps = 8, weight = 80f, note = "", timestamp = 1000L)
        )

        runCatching {
            RoomTransactionRunner(db).run {
                db.setDao().deleteAllSets()
                error("Simulated import failure")
            }
        }

        assertEquals(1, db.setDao().getAllSets().first().size)
    }
}
