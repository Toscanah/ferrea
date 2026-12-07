package com.ghisa.app.di

import com.ghisa.data.repository.ExerciseRepositoryImpl
import com.ghisa.data.repository.RoomTransactionRunner
import com.ghisa.data.repository.SetRepositoryImpl
import com.ghisa.domain.repository.ExerciseRepository
import com.ghisa.domain.repository.SetRepository
import com.ghisa.domain.repository.TransactionRunner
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
