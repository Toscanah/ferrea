package com.ferrea.app.di

import com.ferrea.data.repository.ExerciseRepositoryImpl
import com.ferrea.data.repository.RoomTransactionRunner
import com.ferrea.data.repository.SetRepositoryImpl
import com.ferrea.domain.repository.ExerciseRepository
import com.ferrea.domain.repository.SetRepository
import com.ferrea.domain.repository.TransactionRunner
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindExerciseRepository(
        impl: ExerciseRepositoryImpl
    ): ExerciseRepository

    @Binds
    @Singleton
    abstract fun bindSetRepository(
        impl: SetRepositoryImpl
    ): SetRepository

    @Binds
    @Singleton
    abstract fun bindTransactionRunner(
        impl: RoomTransactionRunner
    ): TransactionRunner
}
