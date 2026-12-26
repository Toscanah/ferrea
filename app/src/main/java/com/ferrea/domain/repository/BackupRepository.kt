package com.ferrea.domain.repository

import kotlinx.serialization.builtins.ListSerializer
import com.ferrea.domain.backup.endingTheDayBefore
import com.ferrea.domain.model.backup.BackupExportDto
import com.ferrea.domain.model.backup.BackupExerciseDto
import com.ferrea.domain.model.backup.BackupSetDto
import com.ferrea.domain.model.backup.BackupStepTierDto
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.StepTier
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

const val CURRENT_EXPORT_FORMAT_VERSION = 2

sealed interface BackupImportResult {
    data class Success(val importedCount: Int, val skippedCount: Int) : BackupImportResult
    data object NoExercisesFound : BackupImportResult
    data object InvalidFormat : BackupImportResult
    data object VersionTooNew : BackupImportResult
    data class Error(val exception: Exception) : BackupImportResult
}

@Singleton
class BackupRepository @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val setRepository: SetRepository,
    private val transactionRunner: TransactionRunner
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        prettyPrint = true
        encodeDefaults = true
    }

    suspend fun exportData(
        outputStream: OutputStream,
        exercises: List<Exercise>,
        sets: List<ExerciseSet>
    ): Result<Unit> = runCatching {
        val exportDto = BackupExportDto(
            formatVersion = CURRENT_EXPORT_FORMAT_VERSION,
            weightUnit = "kg",
            exportedAt = System.currentTimeMillis(),
            exercises = exercises.map { exercise ->
                BackupExerciseDto(
                    id = exercise.id,
                    name = exercise.name,
                    category = exercise.category.name,
                    equipment = exercise.equipment.name,
                    preferredTargetReps = exercise.preferredTargetReps,
                    weightStepKg = exercise.weightStepKg.toDouble(),
                    weightStepLb = exercise.weightStepLb.toDouble(),
                    stepTiersKg = exercise.stepTiersKg?.map { BackupStepTierDto(it.from.toDouble(), it.step.toDouble()) },
                    stepTiersLb = exercise.stepTiersLb?.map { BackupStepTierDto(it.from.toDouble(), it.step.toDouble()) },
                    progressionMode = exercise.progressionMode.name,
                    repsCeiling = exercise.repsCeiling,
                    durationCeilingSeconds = exercise.durationCeilingSeconds,
                    plannedSets = exercise.plannedSets,
                    isUserEdited = exercise.isUserEdited,
                    isArchived = exercise.isArchived
                )
            },
            sets = sets.map { set ->
                BackupSetDto(
                    exerciseId = set.exerciseId,
                    reps = set.reps,
                    weight = set.weight.toDouble(),
                    note = set.note,
                    timestamp = set.timestamp,
                    targetRepsAtLog = set.targetRepsAtLog,
                    stepKgAtLog = set.stepKgAtLog?.toDouble(),
                    stepLbAtLog = set.stepLbAtLog?.toDouble(),
                    plannedSetsAtLog = set.plannedSetsAtLog,
                    isWarmup = set.isWarmup,
                    createdAt = set.createdAt,
                    updatedAt = set.updatedAt,
                    durationSeconds = set.durationSeconds
                )
            }
        )

        val jsonString = json.encodeToString(BackupExportDto.serializer(), exportDto)
        val writer = outputStream.bufferedWriter()
        writer.write(jsonString)
        writer.flush()
    }

    /** Any query opens the database, which is what adds the default exercises on a first launch. */
    suspend fun openDatabase() {
        exerciseRepository.getAllExerciseIds()
    }

    /** Imports the demo build's invented history, moved so that its last session was yesterday. */
    suspend fun importDemo(inputStream: InputStream): BackupImportResult {
        val history = json.decodeFromString(
            BackupExportDto.serializer(), inputStream.bufferedReader().use { it.readText() }
        ).endingTheDayBefore(LocalDate.now(), ZoneId.systemDefault())
        return importData(json.encodeToString(BackupExportDto.serializer(), history).byteInputStream())
    }

    suspend fun importData(inputStream: InputStream): BackupImportResult {
        return try {
            val content = inputStream.bufferedReader().use { it.readText() }.trim()
            if (content.isEmpty()) return BackupImportResult.InvalidFormat

            val setsArray: List<BackupSetDto>
            val exercisesArray: List<BackupExerciseDto>?

            if (content.startsWith("{")) {
                val rootDto = json.decodeFromString(BackupExportDto.serializer(), content)
                if (rootDto.formatVersion > CURRENT_EXPORT_FORMAT_VERSION) {
                    return BackupImportResult.VersionTooNew
                }
                setsArray = rootDto.sets
                exercisesArray = rootDto.exercises
            } else if (content.startsWith("[")) {
                setsArray = json.decodeFromString(ListSerializer(BackupSetDto.serializer()), content)
                exercisesArray = null
            } else {
                return BackupImportResult.InvalidFormat
            }

            // Everything below is one transaction, so a failed restore keeps the existing data.
            transactionRunner.run<BackupImportResult> {
                if (!exercisesArray.isNullOrEmpty()) {
                    for (exDto in exercisesArray) {
                        if (exDto.id.isEmpty()) continue
                        val category = runCatching { Category.valueOf(exDto.category) }.getOrDefault(Category.OTHER)
                        val equipment = runCatching { Equipment.valueOf(exDto.equipment) }.getOrDefault(Equipment.OTHER)
                        val progressionMode = runCatching { ProgressionMode.valueOf(exDto.progressionMode) }.getOrDefault(ProgressionMode.WEIGHT_REPS)

                        val stepTiersKg = exDto.stepTiersKg?.map {
                            StepTier(from = it.from.toFloat(), step = it.step.toFloat())
                        }?.takeIf { it.isNotEmpty() }

                        val stepTiersLb = exDto.stepTiersLb?.map {
                            StepTier(from = it.from.toFloat(), step = it.step.toFloat())
                        }?.takeIf { it.isNotEmpty() }

                        val existingEx = exerciseRepository.getExerciseById(exDto.id)
                        val exerciseToInsert = Exercise(
                            id = exDto.id,
                            name = exDto.name,
                            category = category,
                            equipment = equipment,
                            preferredTargetReps = exDto.preferredTargetReps,
                            weightStepKg = exDto.weightStepKg.toFloat(),
                            weightStepLb = exDto.weightStepLb.toFloat(),
                            stepTiersKg = stepTiersKg,
                            stepTiersLb = stepTiersLb,
                            progressionMode = progressionMode,
                            repsCeiling = exDto.repsCeiling,
                            durationCeilingSeconds = exDto.durationCeilingSeconds,
                            plannedSets = exDto.plannedSets,
                            isUserEdited = exDto.isUserEdited,
                            isArchived = exDto.isArchived
                        )
                        if (existingEx == null) {
                            exerciseRepository.insert(exerciseToInsert)
                        } else {
                            exerciseRepository.update(exerciseToInsert)
                        }
                    }
                }

                val validExerciseIds = exerciseRepository.getAllExerciseIds()
                if (validExerciseIds.isEmpty()) {
                    return@run BackupImportResult.NoExercisesFound
                }

                setRepository.deleteAllSets()

                var skippedCount = 0
                val setsToInsert = ArrayList<ExerciseSet>(setsArray.size)
                val now = System.currentTimeMillis()

                for (setDto in setsArray) {
                    val exerciseId = setDto.exerciseId
                    if (exerciseId.isEmpty() || exerciseId !in validExerciseIds) {
                        skippedCount++
                        continue
                    }

                    val exercise = exerciseRepository.getExerciseById(exerciseId)
                    val timestamp = if (setDto.timestamp > 0) setDto.timestamp else now

                    val targetRepsAtLog = setDto.targetRepsAtLog ?: exercise?.preferredTargetReps
                    val stepKgAtLog = setDto.stepKgAtLog?.toFloat() ?: exercise?.weightStepKg
                    val stepLbAtLog = setDto.stepLbAtLog?.toFloat() ?: exercise?.weightStepLb

                    val createdAt = setDto.createdAt ?: timestamp
                    val updatedAt = setDto.updatedAt ?: timestamp

                    setsToInsert.add(
                        ExerciseSet(
                            exerciseId = exerciseId,
                            reps = setDto.reps,
                            weight = setDto.weight.toFloat(),
                            note = setDto.note,
                            timestamp = timestamp,
                            targetRepsAtLog = targetRepsAtLog,
                            stepKgAtLog = stepKgAtLog,
                            stepLbAtLog = stepLbAtLog,
                            plannedSetsAtLog = setDto.plannedSetsAtLog,
                            isWarmup = setDto.isWarmup,
                            createdAt = createdAt,
                            updatedAt = updatedAt,
                            durationSeconds = setDto.durationSeconds
                        )
                    )
                }

                if (setsToInsert.isNotEmpty()) {
                    setRepository.insertSets(setsToInsert)
                }

                BackupImportResult.Success(importedCount = setsToInsert.size, skippedCount = skippedCount)
            }
        } catch (e: Exception) {
            BackupImportResult.Error(e)
        }
    }
}
