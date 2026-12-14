package com.missionalarm.app.alarm

import com.missionalarm.app.domain.model.AlarmConfig
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale

object AlarmScheduleCalculator {

    fun computeNextTrigger(
        config: AlarmConfig,
        now: ZonedDateTime = ZonedDateTime.now()
    ): ZonedDateTime? {
        if (!config.enabled || config.enabledDays.isEmpty()) return null

        for (offsetDays in 0L..7L) {
            val candidateDate = now.toLocalDate().plusDays(offsetDays)
            if (candidateDate.dayOfWeek in config.enabledDays) {
                val candidateDateTime = candidateDate
                    .atTime(config.hour, config.minute)
                    .atZone(now.zone)
                if (candidateDateTime.isAfter(now)) {
                    return candidateDateTime
                }
            }
        }
        return null
    }

    fun formatNextDayLabel(
        config: AlarmConfig,
        now: ZonedDateTime = ZonedDateTime.now()
    ): String {
        val next = computeNextTrigger(config, now) ?: return "Alarm disabled"
        val today = now.toLocalDate()
        return when (next.toLocalDate()) {
            today -> "Today (${next.dayOfWeek.shortName()})"
            today.plusDays(1) -> "Tomorrow (${next.dayOfWeek.shortName()})"
            else -> next.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        }
    }

    private fun DayOfWeek.shortName(): String =
        getDisplayName(TextStyle.SHORT, Locale.getDefault())
}
