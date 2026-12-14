package com.missionalarm.app.domain.model

data class PoseLandmarkPoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val visibility: Float = 1f,
    val presence: Float = 1f
)

enum class ExercisePhase {
    CALIBRATING,
    UP_READY,
    DESCENDING,
    BOTTOM_REACHED,
    ASCENDING
}

enum class VisibilityQuality {
    NO_PERSON,
    PARTIAL_BODY,
    READY
}

data class ExerciseFeedback(
    val validReps: Int = 0,
    val rejectedAttempts: Int = 0,
    val phase: ExercisePhase = ExercisePhase.CALIBRATING,
    val visibilityQuality: VisibilityQuality = VisibilityQuality.NO_PERSON,
    val primaryAngleDegrees: Float? = null,
    val statusMessage: String = "Step into camera view",
    val lastRejectionReason: String? = null
)

enum class MissionRecordStatus {
    COMPLETED,
    MISSED
}

data class MissionRecord(
    val id: Long = 0L,
    val dateIso: String,
    val scheduledTimeText: String,
    val status: MissionRecordStatus,
    val startedAtMillis: Long,
    val completedAtMillis: Long,
    val durationSeconds: Int,
    val pushUpSet1Reps: Int,
    val squatReps: Int,
    val pushUpSet2Reps: Int,
    val strictModeUsed: Boolean
)
