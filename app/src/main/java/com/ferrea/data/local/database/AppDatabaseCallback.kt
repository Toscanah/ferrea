package com.ferrea.data.local.database

import com.ferrea.data.local.datastore.AppStateStore
import android.content.Context
import android.util.Log
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ferrea.data.local.dao.ExerciseDao
import com.ferrea.data.local.entities.ExerciseEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Provider

const val BUNDLED_DEFAULT_EXERCISES_SEED_VERSION = 3

class AppDatabaseCallback @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val exerciseDaoProvider: Provider<ExerciseDao>,
    private val appStateStoreProvider: Provider<AppStateStore>
) : RoomDatabase.Callback() {
    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            syncDefaultExercises()
        }
    }

    private suspend fun syncDefaultExercises() {
        try {
            val appStateStore = appStateStoreProvider.get()
            // Wait for non-null appState to guarantee data is fully loaded
            val appState = appStateStore.state.first { it != null }!!

            if (appState.lastSeededVersion >= BUNDLED_DEFAULT_EXERCISES_SEED_VERSION) {
                Log.d("AppDatabaseCallback", "Default exercises already seeded (version ${appState.lastSeededVersion} >= $BUNDLED_DEFAULT_EXERCISES_SEED_VERSION). Skipping.")
                return
            }

            val dao = exerciseDaoProvider.get()

            // 1. Read the file from assets
            val jsonString = context.assets.open("default_exercises.json")
                .bufferedReader()
                .use { it.readText() }

            // 2. Parse the JSON string into a List of Entities
            val defaults = Json.decodeFromString<List<ExerciseEntity>>(jsonString)

            Log.i("AppDatabaseCallback", "Parsing ${defaults.size} default exercises for initial seeding (version: $BUNDLED_DEFAULT_EXERCISES_SEED_VERSION)")
            var newInsertedCount = 0
            var updatedCount = 0
            for (exercise in defaults) {
                val existing = dao.getExerciseById(exercise.id)
                if (existing == null) {
                    dao.insertExercise(exercise)
                    newInsertedCount++
                    Log.d("AppDatabaseCallback", "Inserted new default: ${exercise.name}")
                } else if (existing.plannedSets == null && exercise.plannedSets != null) {
                    val updated = existing.copy(plannedSets = exercise.plannedSets)
                    dao.updateExercise(updated)
                    updatedCount++
                    Log.d("AppDatabaseCallback", "Loaded default plannedSets for ${exercise.name}: ${exercise.plannedSets}")
                }
            }

            appStateStore.updateState {
                it.copy(lastSeededVersion = BUNDLED_DEFAULT_EXERCISES_SEED_VERSION)
            }
            Log.i("AppDatabaseCallback", "Completed seeding. Inserted $newInsertedCount new exercises, updated $updatedCount default plannedSets.")
        } catch (e: Exception) {
            Log.e("AppDatabaseCallback", "Error seeding default exercises", e)
        }
    }
}
