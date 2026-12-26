package com.ferrea.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ferrea.data.local.dao.ExerciseDao
import com.ferrea.data.local.dao.SetDao
import com.ferrea.data.local.entities.ExerciseEntity
import com.ferrea.data.local.entities.SetEntity

@Database(entities = [ExerciseEntity::class, SetEntity::class], version = 8, exportSchema = true)
@TypeConverters(StepTierConverters::class, ProgressionModeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun setDao(): SetDao

    companion object {
        // Version 7 is the baseline; older migrations were removed before the first release.
        // Add each schema change here as MIGRATION_8_9 and so on, and list it in DatabaseModule.
        // IMPORTANT: Shipped migrations must never be edited, only new ones added.

        /** Timed exercises: the hold's seconds on a set, and the ceiling in seconds on an exercise. */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sets ADD COLUMN durationSeconds INTEGER")
                db.execSQL("ALTER TABLE exercises ADD COLUMN durationCeilingSeconds INTEGER")
            }
        }
    }
}
