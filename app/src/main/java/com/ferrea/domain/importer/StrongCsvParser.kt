package com.ferrea.domain.importer

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** One logged set read from a Strong CSV export, before it is matched to a Ferrea exercise. */
data class ImportedSet(
    val exerciseName: String,
    val startMillis: Long,
    /** Position of the row inside its workout, which keeps the sets in the order they were done. */
    val indexInWorkout: Int,
    /** Weight in the unit the file was written in (the file does not say which). */
    val weight: Double,
    val reps: Int,
    val isWarmup: Boolean,
    val note: String
)

sealed interface StrongParseResult {
    data class Success(
        val sets: List<ImportedSet>,
        val workoutCount: Int,
        /** Rows that cannot become a set: timed or distance rows, assisted exercises, empty rows. */
        val skippedCount: Int
    ) : StrongParseResult

    /** The header is not the one Strong writes. */
    data object Unsupported : StrongParseResult
}

/**
 * Reads the CSV that Strong exports: one row per set with the header
 * `Date, Workout Name, Duration, Exercise Name, Set Order, Weight, Reps, Distance, Seconds, Notes, ...`.
 * The delimiter is detected from the header (comma, semicolon or tab), and columns are found by name,
 * so extra or reordered columns do not matter.
 */
object StrongCsvParser {
    /** Sets of one workout are spaced this far apart, so their order survives in the timestamps. */
    const val SET_SPACING_MS = 60_000L

    /** Some exports start with a byte order mark, which is not part of the header. */
    private const val BYTE_ORDER_MARK = "\uFEFF"

    private val dateTimeFormats = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
        DateTimeFormatter.ISO_LOCAL_DATE_TIME
    )

    fun parse(text: String, zone: ZoneId = ZoneId.systemDefault()): StrongParseResult {
        val content = text.removePrefix(BYTE_ORDER_MARK)
        val delimiter = detectDelimiter(content)
        val rows = parseCsv(content, delimiter)
        if (rows.isEmpty()) return StrongParseResult.Unsupported

        val header = rows.first().map { it.trim().lowercase() }
        val dateColumn = header.indexOf("date")
        val workoutColumn = header.indexOf("workout name")
        val exerciseColumn = header.indexOf("exercise name")
        val setOrderColumn = header.indexOf("set order")
        val weightColumn = header.indexOf("weight")
        val repsColumn = header.indexOf("reps")
        val notesColumn = header.indexOf("notes")
        if (listOf(dateColumn, exerciseColumn, weightColumn, repsColumn).any { it < 0 }) {
            return StrongParseResult.Unsupported
        }

        val sets = ArrayList<ImportedSet>()
        val rowsPerWorkout = HashMap<String, Int>()
        var skipped = 0

        for (row in rows.drop(1)) {
            fun cell(column: Int): String = if (column in row.indices) row[column].trim() else ""

            val exerciseName = cell(exerciseColumn)
            val start = parseDate(cell(dateColumn), zone)
            val reps = parseNumber(cell(repsColumn))?.toInt() ?: 0
            val weight = parseNumber(cell(weightColumn)) ?: 0.0
            val isAssisted = exerciseName.contains("(assisted", ignoreCase = true)

            // Timed and distance rows have no reps, and an assisted weight means the opposite of a load.
            if (exerciseName.isEmpty() || start == null || reps <= 0 || weight < 0.0 || isAssisted) {
                skipped++
                continue
            }

            val workoutKey = "$start|${cell(workoutColumn)}"
            val index = rowsPerWorkout.getOrDefault(workoutKey, 0)
            rowsPerWorkout[workoutKey] = index + 1

            sets += ImportedSet(
                exerciseName = exerciseName,
                startMillis = start,
                indexInWorkout = index,
                weight = weight,
                reps = reps,
                // Strong marks warm-up sets with "W" in the set order column.
                isWarmup = cell(setOrderColumn).equals("W", ignoreCase = true),
                note = cell(notesColumn)
            )
        }

        return StrongParseResult.Success(
            sets = sets,
            workoutCount = rowsPerWorkout.size,
            skippedCount = skipped
        )
    }

    private fun detectDelimiter(content: String): Char {
        val headerLine = content.substringBefore('\n')
        return listOf(',', ';', '\t')
            .maxByOrNull { delimiter -> headerLine.count { it == delimiter } }
            ?.takeIf { headerLine.contains(it) } ?: ','
    }

    private fun parseDate(text: String, zone: ZoneId): Long? {
        for (format in dateTimeFormats) {
            val parsed = runCatching { LocalDateTime.parse(text, format) }.getOrNull()
            if (parsed != null) return parsed.atZone(zone).toInstant().toEpochMilli()
        }
        // A date without a time sits at noon, so it cannot slip to a neighbouring day.
        val dateOnly = runCatching { LocalDate.parse(text) }.getOrNull() ?: return null
        return dateOnly.atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
    }

    /** Accepts "47.5" and "47,5". */
    private fun parseNumber(text: String): Double? = text.replace(',', '.').toDoubleOrNull()

    /** Splits CSV text into rows of fields, honouring quoted fields with delimiters, quotes and newlines. */
    internal fun parseCsv(text: String, delimiter: Char): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false

        fun endField() {
            row.add(field.toString())
            field.setLength(0)
        }

        fun endRow() {
            endField()
            // Blank lines come out as one empty field and carry no data.
            if (!(row.size == 1 && row[0].isEmpty())) rows.add(row)
            row = ArrayList()
        }

        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    delimiter -> endField()
                    '\r' -> Unit
                    '\n' -> endRow()
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }
}
