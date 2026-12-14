package com.missionalarm.app.domain.model

enum class MissionType {
    PUSH_UPS_SET_1,
    WASH_FACE,
    BODYWEIGHT_SQUATS,
    PUSH_UPS_SET_2,
    DRINK_WATER
}

enum class VerificationMode {
    CAMERA_AI_POSE,
    MANUAL_CONFIRMATION
}

data class MissionStep(
    val index: Int,
    val code: String,
    val title: String,
    val subtitle: String,
    val instructions: String,
    val positioningHint: String,
    val type: MissionType,
    val verificationMode: VerificationMode,
    val targetReps: Int = 1
)

object DefaultMorningRoutine {
    fun buildSteps(pushUpTarget: Int = 10, squatTarget: Int = 20): List<MissionStep> {
        val safePushUps = pushUpTarget.coerceIn(1, 100)
        val safeSquats = squatTarget.coerceIn(1, 150)
        return listOf(
            MissionStep(
                index = 0,
                code = "MISSION 01",
                title = "PUSH-UPS — SET 1",
                subtitle = "$safePushUps strict repetitions verified by camera",
                instructions = "Lower your chest with elbows bent below 100° and press back to full arm extension. Partial reps are rejected.",
                positioningHint = "Place phone on the floor 1.5–2 m away angled toward your side/front so head, shoulders, elbows, wrists, and hips are visible.",
                type = MissionType.PUSH_UPS_SET_1,
                verificationMode = VerificationMode.CAMERA_AI_POSE,
                targetReps = safePushUps
            ),
            MissionStep(
                index = 1,
                code = "MISSION 02",
                title = "WASH FACE",
                subtitle = "Cold water facial reset",
                instructions = "Go to the sink and thoroughly wash your face with cold water to eliminate sleep inertia. Confirm only after completing.",
                positioningHint = "No camera required for this step.",
                type = MissionType.WASH_FACE,
                verificationMode = VerificationMode.MANUAL_CONFIRMATION,
                targetReps = 1
            ),
            MissionStep(
                index = 2,
                code = "MISSION 03",
                title = "BODYWEIGHT SQUATS",
                subtitle = "$safeSquats strict repetitions verified by camera",
                instructions = "Stand upright, drop hips until knees bend past 105°, then drive fully back up to standing. Incomplete squats are rejected.",
                positioningHint = "Prop phone vertically 2–2.5 m away so your entire body from shoulders to ankles fits inside the frame.",
                type = MissionType.BODYWEIGHT_SQUATS,
                verificationMode = VerificationMode.CAMERA_AI_POSE,
                targetReps = safeSquats
            ),
            MissionStep(
                index = 3,
                code = "MISSION 04",
                title = "PUSH-UPS — SET 2",
                subtitle = "$safePushUps strict repetitions (second set)",
                instructions = "Execute your second full set of $safePushUps clean push-ups with full range of motion.",
                positioningHint = "Return to push-up position in clear camera view showing shoulders, elbows, wrists, and hips.",
                type = MissionType.PUSH_UPS_SET_2,
                verificationMode = VerificationMode.CAMERA_AI_POSE,
                targetReps = safePushUps
            ),
            MissionStep(
                index = 4,
                code = "MISSION 05",
                title = "DRINK WATER",
                subtitle = "Hydration protocol",
                instructions = "Drink a full glass of water immediately. Confirm completion to silence the alarm and log today's mission.",
                positioningHint = "Final checkpoint before alarm silence.",
                type = MissionType.DRINK_WATER,
                verificationMode = VerificationMode.MANUAL_CONFIRMATION,
                targetReps = 1
            )
        )
    }
}
