package com.ferrea.data.local.database

import androidx.room.TypeConverter
import com.ferrea.domain.model.StepTier
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class StepTierConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStepTierList(value: List<StepTier>?): String? {
        if (value.isNullOrEmpty()) return null
        return json.encodeToString(value)
    }

    @TypeConverter
    fun toStepTierList(value: String?): List<StepTier>? {
        if (value.isNullOrBlank()) return null
        return runCatching {
            json.decodeFromString<List<StepTier>>(value)
        }.getOrNull().takeUnless { it.isNullOrEmpty() }
    }
}
