package com.ghisa.data.repository

import androidx.room.withTransaction
import com.ghisa.data.local.database.AppDatabase
import com.ghisa.domain.repository.TransactionRunner
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomTransactionRunner @Inject constructor(
    private val database: AppDatabase
) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = database.withTransaction { block() }
}
