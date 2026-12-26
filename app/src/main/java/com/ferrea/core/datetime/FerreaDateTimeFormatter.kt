package com.ferrea.core.datetime

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.ferrea.data.local.datastore.DateFormatOption
import com.ferrea.data.local.datastore.TimeFormatOption
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import com.ferrea.core.locale.AppLocale
import com.ferrea.domain.text.Words
import com.ferrea.domain.text.Phrase

class AppDateFormatter(
    val dateFormat: DateFormatOption = DateFormatOption.SYSTEM,
    val timeFormat: TimeFormatOption = TimeFormatOption.SYSTEM,
    val zoneId: ZoneId = ZoneId.systemDefault(),
    val locale: Locale = Locale.getDefault(),
    val is24HourSystem: Boolean = false,
    private val patternProvider: ((skeleton: String, locale: Locale) -> String?)? = null,
    /**
     * The phone's locale, which decides the date order on "System". [locale] is the app language and
     * only supplies the month and day names.
     */
    val regionLocale: Locale = locale
) {
    // With the app in another language than the phone, the phone's own patterns would bring its
    // words along, so only its day, month and year order is borrowed.
    private val wordedDateFormat: DateFormatOption =
        if (dateFormat == DateFormatOption.SYSTEM && regionLocale.language != locale.language) {
            dateOrderOf(getBestPattern("yMd", "dd/MM/yyyy", regionLocale))
        } else {
            dateFormat
        }

    private val dateDtf: DateTimeFormatter = buildDateDtf()
    private val dateLongDtf: DateTimeFormatter = buildDateLongDtf()
    private val dateShortDtf: DateTimeFormatter = buildDateShortDtf()
    private val monthYearDtf: DateTimeFormatter = buildMonthYearDtf()
    private val monthShortDtf: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", locale).withZone(zoneId)
    private val yearDtf: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy", locale).withZone(zoneId)
    private val timeDtf: DateTimeFormatter = buildTimeDtf()

    private fun getBestPattern(skeleton: String, fallbackPattern: String, forLocale: Locale = locale): String {
        return patternProvider?.invoke(skeleton, forLocale)
            ?: runCatching {
                android.text.format.DateFormat.getBestDateTimePattern(forLocale, skeleton)
            }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: fallbackPattern
    }

    private fun buildDateDtf(): DateTimeFormatter {
        val pattern = when (dateFormat) {
            DateFormatOption.DMY -> "dd/MM/yyyy"
            DateFormatOption.MDY -> "MM/dd/yyyy"
            DateFormatOption.YMD -> "yyyy-MM-dd"
            DateFormatOption.SYSTEM -> getBestPattern("yMd", "dd/MM/yyyy", regionLocale)
        }
        return DateTimeFormatter.ofPattern(pattern, locale).withZone(zoneId)
    }

    private fun buildDateLongDtf(): DateTimeFormatter {
        val pattern = when (wordedDateFormat) {
            DateFormatOption.DMY -> "d MMM yyyy"
            DateFormatOption.MDY -> "MMM d, yyyy"
            DateFormatOption.YMD -> "yyyy-MM-dd"
            DateFormatOption.SYSTEM -> getBestPattern("yMMMd", "d MMM yyyy")
        }
        return DateTimeFormatter.ofPattern(pattern, locale).withZone(zoneId)
    }

    private fun buildDateShortDtf(): DateTimeFormatter {
        val pattern = when (wordedDateFormat) {
            DateFormatOption.DMY -> "d MMM"
            DateFormatOption.MDY -> "MMM d"
            DateFormatOption.YMD -> "MM-dd"
            DateFormatOption.SYSTEM -> getBestPattern("MMMd", "d MMM")
        }
        return DateTimeFormatter.ofPattern(pattern, locale).withZone(zoneId)
    }

    private fun buildMonthYearDtf(): DateTimeFormatter {
        val pattern = when (wordedDateFormat) {
            DateFormatOption.YMD -> "yyyy-MM"
            DateFormatOption.DMY, DateFormatOption.MDY -> "MMM yyyy"
            DateFormatOption.SYSTEM -> getBestPattern("yMMM", "MMM yyyy")
        }
        return DateTimeFormatter.ofPattern(pattern, locale).withZone(zoneId)
    }

    /** Whether times read as a 24-hour clock, following the app setting first. */
    val is24HourClock: Boolean
        get() = when (timeFormat) {
            TimeFormatOption.H12 -> false
            TimeFormatOption.H24 -> true
            TimeFormatOption.SYSTEM -> is24HourSystem
        }

    private fun buildTimeDtf(): DateTimeFormatter {
        val pattern = when (timeFormat) {
            TimeFormatOption.H12 -> "h:mm a"
            TimeFormatOption.H24 -> "HH:mm"
            TimeFormatOption.SYSTEM -> if (is24HourSystem) "HH:mm" else "h:mm a"
        }
        return DateTimeFormatter.ofPattern(pattern, locale).withZone(zoneId)
    }

    fun date(millis: Long): String = dateDtf.format(Instant.ofEpochMilli(millis))

    fun dateLong(millis: Long): String = dateLongDtf.format(Instant.ofEpochMilli(millis))

    fun dateShort(millis: Long): String = dateShortDtf.format(Instant.ofEpochMilli(millis))

    fun monthYear(millis: Long): String = monthYearDtf.format(Instant.ofEpochMilli(millis))

    /** The month alone ("Jan"), for chart marks. */
    fun monthShort(millis: Long): String = monthShortDtf.format(Instant.ofEpochMilli(millis))

    /** The year alone ("2024"), for chart marks. */
    fun year(millis: Long): String = yearDtf.format(Instant.ofEpochMilli(millis))

    /** [dateShort] for a date in [today]'s year, [dateLong] otherwise, so an older date says which year. */
    fun dateShortOrLong(millis: Long, today: LocalDate): String =
        if (Instant.ofEpochMilli(millis).atZone(zoneId).year == today.year) dateShort(millis) else dateLong(millis)

    fun time(millis: Long): String = timeDtf.format(Instant.ofEpochMilli(millis))

    fun dateTime(millis: Long): String = "${date(millis)} ${time(millis)}"

    fun relativeDay(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val targetDate = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
        val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()

        return when (targetDate) {
            nowDate -> Words(Phrase.DAY_TODAY)
            nowDate.minusDays(1) -> Words(Phrase.DAY_YESTERDAY)
            else -> dateLong(millis)
        }
    }
}

/** The day, month and year order a numeric date pattern uses. */
internal fun dateOrderOf(pattern: String): DateFormatOption {
    val year = pattern.indexOf('y')
    val month = pattern.indexOf('M')
    val day = pattern.indexOf('d')
    return when {
        year in 0 until month -> DateFormatOption.YMD
        month in 0 until day -> DateFormatOption.MDY
        else -> DateFormatOption.DMY
    }
}

val LocalAppDateFormatter = staticCompositionLocalOf {
    AppDateFormatter()
}

object AppDateTimeFormatter {

    /** Without a context (unit tests) both locales are the default one. */
    private fun appFormatter(
        context: Context?,
        dateFormat: DateFormatOption = DateFormatOption.SYSTEM,
        timeFormat: TimeFormatOption = TimeFormatOption.SYSTEM
    ) = AppDateFormatter(
        dateFormat = dateFormat,
        timeFormat = timeFormat,
        locale = if (context == null) Locale.getDefault() else AppLocale.text,
        regionLocale = if (context == null) Locale.getDefault() else AppLocale.phone,
        is24HourSystem = context?.let { AppLocale.phoneUses24Hour(it) } ?: false
    )

    fun formatDate(
        timestamp: Long,
        option: DateFormatOption,
        context: Context? = null
    ): String {
        return appFormatter(context, dateFormat = option).date(timestamp)
    }

    fun formatTime(
        timestamp: Long,
        option: TimeFormatOption,
        context: Context? = null
    ): String {
        return appFormatter(context, timeFormat = option).time(timestamp)
    }

    fun formatDateTime(
        timestamp: Long,
        dateFormat: DateFormatOption,
        timeFormat: TimeFormatOption,
        context: Context? = null
    ): String {
        return appFormatter(context, dateFormat, timeFormat).dateTime(timestamp)
    }

    fun formatDateFormatOptionLabel(
        option: DateFormatOption,
        context: Context?,
        timestamp: Long = System.currentTimeMillis()
    ): String {
        val baseLabel = when (option) {
            DateFormatOption.SYSTEM -> Words(Phrase.OPTION_SYSTEM)
            DateFormatOption.DMY -> Words(Phrase.DATE_FORMAT_DMY)
            DateFormatOption.MDY -> Words(Phrase.DATE_FORMAT_MDY)
            DateFormatOption.YMD -> Words(Phrase.DATE_FORMAT_YMD)
        }
        val sample = formatDate(timestamp, option, context)
        return "$baseLabel ($sample)"
    }

    fun formatTimeFormatOptionLabel(
        option: TimeFormatOption,
        context: Context?,
        timestamp: Long = System.currentTimeMillis()
    ): String {
        val baseLabel = when (option) {
            TimeFormatOption.SYSTEM -> Words(Phrase.OPTION_SYSTEM)
            TimeFormatOption.H12 -> Words(Phrase.TIME_FORMAT_12)
            TimeFormatOption.H24 -> Words(Phrase.TIME_FORMAT_24)
        }
        val sample = formatTime(timestamp, option, context)
        return "$baseLabel ($sample)"
    }
}

object DateUtils {
    fun startOfDayMillis(timestamp: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return Instant.ofEpochMilli(timestamp)
            .atZone(zoneId)
            .toLocalDate()
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun endOfDayMillis(timestamp: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return Instant.ofEpochMilli(timestamp)
            .atZone(zoneId)
            .toLocalDate()
            .atTime(LocalTime.MAX)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun daysBetween(fromMillis: Long, toMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Int {
        val fromDate = Instant.ofEpochMilli(fromMillis).atZone(zoneId).toLocalDate()
        val toDate = Instant.ofEpochMilli(toMillis).atZone(zoneId).toLocalDate()
        return ChronoUnit.DAYS.between(fromDate, toDate).toInt()
    }
}

fun isSameLocalDay(timestamp: Long, selectedDateMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
    val date1 = Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDate()
    val date2 = Instant.ofEpochMilli(selectedDateMillis).atZone(zoneId).toLocalDate()
    return date1 == date2
}

fun localDayMillisToDatePickerUtcMillis(localDayMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
    val localDate = Instant.ofEpochMilli(localDayMillis).atZone(zoneId).toLocalDate()
    return localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

fun datePickerUtcMillisToLocalDayMillis(datePickerUtcMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
    val utcDate = Instant.ofEpochMilli(datePickerUtcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    return utcDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
}
