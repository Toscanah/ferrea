package com.ghisa.data.local.database

import androidx.room.TypeConverter
import com.ghisa.domain.model.ProgressionMode

class ProgressionModeConverters {
    @TypeConverter
    fun fromProgressionMode(mode: ProgressionMode?): String? = mode?.name

    @TypeConverter
    fun toProgressionMode(value: String?): ProgressionMode? {
        if (value.isNullOrBlank()) return ProgressionMode.WEIGHT_REPS
        return runCatching { ProgressionMode.valueOf(value) }.getOrDefault(ProgressionMode.WEIGHT_REPS)
    }
}
