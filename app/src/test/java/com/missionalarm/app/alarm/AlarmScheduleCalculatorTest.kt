package com.missionalarm.app.alarm

import com.missionalarm.app.domain.model.AlarmConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmScheduleCalculatorTest {

    @Test
    fun `disabled alarm returns null next trigger`() {
        val config = AlarmConfig(enabled = false)
        val now = ZonedDateTime.of(2026, 3, 2, 6, 0, 0, 0, ZoneId.of("UTC"))
        assertNull(AlarmScheduleCalculator.computeNextTrigger(config, now))
    }

    @Test
    fun `schedules same day when current time is before 06 30`() {
        val config = AlarmConfig(enabled = true, hour = 6, minute = 30)
        val now = ZonedDateTime.of(2026, 3, 2, 5, 45, 0, 0, ZoneId.of("UTC")) // Monday
        val next = AlarmScheduleCalculator.computeNextTrigger(config, now)

        assertEquals(2, next?.dayOfMonth)
        assertEquals(6, next?.hour)
        assertEquals(30, next?.minute)
    }

    @Test
    fun `schedules next enabled day when today alarm time already passed`() {
        val config = AlarmConfig(
            enabled = true,
            hour = 6,
            minute = 30,
            enabledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        )
        // Monday 07:00 AM -> next must be Wednesday 06:30 AM
        val now = ZonedDateTime.of(2026, 3, 2, 7, 0, 0, 0, ZoneId.of("UTC"))
        val next = AlarmScheduleCalculator.computeNextTrigger(config, now)

        assertEquals(DayOfWeek.WEDNESDAY, next?.dayOfWeek)
        assertEquals(4, next?.dayOfMonth)
        assertEquals(6, next?.hour)
        assertEquals(30, next?.minute)
    }
}
