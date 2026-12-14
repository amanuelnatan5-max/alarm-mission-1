package com.missionalarm.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mission_history")
data class MissionHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateIso: String,
    val scheduledTimeText: String,
    val status: String,
    val startedAtMillis: Long,
    val completedAtMillis: Long,
    val durationSeconds: Int,
    val pushUpSet1Reps: Int,
    val squatReps: Int,
    val pushUpSet2Reps: Int,
    val strictModeUsed: Boolean
)
