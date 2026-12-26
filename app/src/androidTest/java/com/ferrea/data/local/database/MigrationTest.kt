package com.ferrea.data.local.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val TEST_DB = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    /** Baseline check. Add a test here for every new migration. */
    @Test
    fun baselineSchemaOpens() {
        helper.createDatabase(TEST_DB, 7).close()
    }

    /** 7 to 8 adds the timed-exercise columns and must keep every existing row as it was. */
    @Test
    fun migration7To8KeepsDataAndAddsDurationColumns() {
        helper.createDatabase(TEST_DB, 7).apply {
            execSQL(
                "INSERT INTO exercises (id, name, preferredTargetReps, weightStep, weightStepLb, progressionMode, " +
                    "category, equipment, isUserEdited, isArchived) " +
                    "VALUES ('x', 'Bench', 8, 2.5, 5.0, 'WEIGHT_REPS', 'CHEST', 'BARBELL', 0, 0)"
            )
            execSQL(
                "INSERT INTO sets (exerciseId, reps, weight, note, timestamp, isWarmup, createdAt, updatedAt) " +
                    "VALUES ('x', 8, 60.0, '', 1000, 0, 1000, 1000)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 8, true, AppDatabase.MIGRATION_7_8)

        db.query("SELECT name, durationCeilingSeconds FROM exercises WHERE id = 'x'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Bench", cursor.getString(0))
            assertTrue(cursor.isNull(1))
        }
        db.query("SELECT reps, weight, durationSeconds FROM sets WHERE exerciseId = 'x'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(8, cursor.getInt(0))
            assertEquals(60.0, cursor.getDouble(1), 0.0001)
            assertTrue(cursor.isNull(2))
        }
    }
}
