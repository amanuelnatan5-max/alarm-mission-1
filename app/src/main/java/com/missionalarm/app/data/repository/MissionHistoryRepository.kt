package com.missionalarm.app.data.repository

import com.missionalarm.app.data.local.MissionHistoryDao
import com.missionalarm.app.data.local.MissionHistoryEntity
import com.missionalarm.app.domain.model.MissionRecord
import com.missionalarm.app.domain.model.MissionRecordStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

data class HistoryStats(
    val totalCompleted: Int = 0,
    val totalMissed: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0
)

class MissionHistoryRepository(
    private val dao: MissionHistoryDao
) {
    val recordsFlow: Flow<List<MissionRecord>> = dao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val totalCompletedFlow: Flow<Int> = dao.observeCompletedCount()

    val statsFlow: Flow<HistoryStats> = recordsFlow.map { records ->
        computeStats(records)
    }

    suspend fun recordCompletion(
        dateIso: String,
        scheduledTimeText: String,
        startedAtMillis: Long,
        completedAtMillis: Long,
        pushUpSet1Reps: Int,
        squatReps: Int,
        pushUpSet2Reps: Int,
        strictModeUsed: Boolean
    ) {
        val durationSeconds = ((completedAtMillis - startedAtMillis) / 1000L).toInt().coerceAtLeast(1)
        dao.insert(
            MissionHistoryEntity(
                dateIso = dateIso,
                scheduledTimeText = scheduledTimeText,
                status = MissionRecordStatus.COMPLETED.name,
                startedAtMillis = startedAtMillis,
                completedAtMillis = completedAtMillis,
                durationSeconds = durationSeconds,
                pushUpSet1Reps = pushUpSet1Reps,
                squatReps = squatReps,
                pushUpSet2Reps = pushUpSet2Reps,
                strictModeUsed = strictModeUsed
            )
        )
    }

    suspend fun recordMissedIfAbsent(
        dateIso: String,
        scheduledTimeText: String,
        scheduledAtMillis: Long,
        strictModeUsed: Boolean
    ) {
        if (dao.getByDateIso(dateIso) != null) return
        dao.insert(
            MissionHistoryEntity(
                dateIso = dateIso,
                scheduledTimeText = scheduledTimeText,
                status = MissionRecordStatus.MISSED.name,
                startedAtMillis = scheduledAtMillis,
                completedAtMillis = scheduledAtMillis,
                durationSeconds = 0,
                pushUpSet1Reps = 0,
                squatReps = 0,
                pushUpSet2Reps = 0,
                strictModeUsed = strictModeUsed
            )
        )
    }

    companion object {
        fun computeStats(records: List<MissionRecord>, today: LocalDate = LocalDate.now()): HistoryStats {
            val completedDates = records
                .filter { it.status == MissionRecordStatus.COMPLETED }
                .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
                .toSortedSet()

            val totalCompleted = records.count { it.status == MissionRecordStatus.COMPLETED }
            val totalMissed = records.count { it.status == MissionRecordStatus.MISSED }

            var bestStreak = 0
            var running = 0
            var prev: LocalDate? = null
            for (date in completedDates) {
                running = if (prev != null && prev.plusDays(1) == date) running + 1 else 1
                if (running > bestStreak) bestStreak = running
                prev = date
            }

            var currentStreak = 0
            var cursor = when {
                completedDates.contains(today) -> today
                completedDates.contains(today.minusDays(1)) -> today.minusDays(1)
                else -> null
            }
            while (cursor != null && completedDates.contains(cursor)) {
                currentStreak++
                cursor = cursor.minusDays(1)
            }

            return HistoryStats(
                totalCompleted = totalCompleted,
                totalMissed = totalMissed,
                currentStreak = currentStreak,
                bestStreak = bestStreak
            )
        }
    }

    private fun MissionHistoryEntity.toDomain(): MissionRecord = MissionRecord(
        id = id,
        dateIso = dateIso,
        scheduledTimeText = scheduledTimeText,
        status = runCatching { MissionRecordStatus.valueOf(status) }
            .getOrDefault(MissionRecordStatus.COMPLETED),
        startedAtMillis = startedAtMillis,
        completedAtMillis = completedAtMillis,
        durationSeconds = durationSeconds,
        pushUpSet1Reps = pushUpSet1Reps,
        squatReps = squatReps,
        pushUpSet2Reps = pushUpSet2Reps,
        strictModeUsed = strictModeUsed
    )
}
