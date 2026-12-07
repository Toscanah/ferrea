package com.ghisa.domain.repository

/** Runs [block] atomically: if it throws, every database write made inside it is rolled back. */
interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}
