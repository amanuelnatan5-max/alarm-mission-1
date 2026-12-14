package com.missionalarm.app.domain.model

import java.time.DayOfWeek

data class AlarmConfig(
    val enabled: Boolean = true,
    val hour: Int = 6,
    val minute: Int = 30,
    val enabledDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val strictMode: Boolean = true,
    val pushUpTarget: Int = 10,
    val squatTarget: Int = 20,
    val vibrationEnabled: Boolean = true,
    val alarmToneUri: String? = null,
    val alarmVolumePercent: Int = 95
) {
    fun formattedTime(): String {
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val amPm = if (hour < 12) "AM" else "PM"
        return String.format("%02d:%02d %s", displayHour, minute, amPm)
    }

    fun formatted24Hour(): String = String.format("%02d:%02d", hour, minute)
}
