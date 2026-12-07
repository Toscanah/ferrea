package com.ghisa.app.di

import android.content.Context
import androidx.room.Room
import com.ghisa.data.local.dao.ExerciseDao
import com.ghisa.data.local.dao.SetDao
import com.ghisa.data.local.database.AppDatabase
import com.ghisa.data.local.database.AppDatabaseCallback
import com.ghisa.data.local.datastore.AppStateStore
import com.ghisa.data.local.datastore.SettingsStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSettingsStore(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ): SettingsStore = SettingsStore(context, ioDispatcher)

    @Provides
    @Singleton
    fun provideAppStateStore(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ): AppStateStore = AppStateStore(context, ioDispatcher)

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        callback: AppDatabaseCallback
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "ghisa_database"
        )
            // Register new migrations here, in order.
            .addMigrations(AppDatabase.MIGRATION_7_8)
            .addCallback(callback)
            .build()
    }

    @Provides
    fun provideExerciseDao(db: AppDatabase): ExerciseDao = db.exerciseDao()

    @Provides
    fun provideSetDao(db: AppDatabase): SetDao = db.setDao()
}
