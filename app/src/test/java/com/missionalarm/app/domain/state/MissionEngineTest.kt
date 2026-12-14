package com.missionalarm.app.domain.state

import com.missionalarm.app.domain.model.MissionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionEngineTest {

    @Test
    fun `full five mission strict workflow advances sequentially and stops alarm only after mission 5`() {
        val engine = MissionEngine()
        engine.startMissionSession(
            pushUpTarget = 10,
            squatTarget = 20,
            strictMode = true,
            isTestRun = false,
            nowMillis = 1_000L
        )

        assertTrue(engine.state.value.isAlarmRinging)
        assertFalse(engine.canDismissWithoutCompleting())
        assertFalse(engine.dismissIfAllowed())

        // Cannot manually bypass camera mission 01
        assertFalse(engine.confirmManualMission(2_000L))
        assertEquals(MissionType.PUSH_UPS_SET_1, engine.state.value.currentStep?.type)

        // Complete Mission 01: 10 push-ups
        assertFalse(engine.updateCameraRepetitionCount(5, 3_000L))
        assertEquals(5, engine.state.value.currentReps)
        assertFalse(engine.updateCameraRepetitionCount(10, 4_000L))
        assertEquals(MissionType.WASH_FACE, engine.state.value.currentStep?.type)
        assertTrue(engine.state.value.isAlarmRinging)

        // Complete Mission 02: Wash Face
        assertFalse(engine.confirmManualMission(5_000L))
        assertEquals(MissionType.BODYWEIGHT_SQUATS, engine.state.value.currentStep?.type)
        assertTrue(engine.state.value.isAlarmRinging)

        // Complete Mission 03: 20 squats
        assertFalse(engine.updateCameraRepetitionCount(20, 6_000L))
        assertEquals(MissionType.PUSH_UPS_SET_2, engine.state.value.currentStep?.type)
        assertTrue(engine.state.value.isAlarmRinging)

        // Complete Mission 04: 10 push-ups (second set)
        assertFalse(engine.updateCameraRepetitionCount(10, 7_000L))
        assertEquals(MissionType.DRINK_WATER, engine.state.value.currentStep?.type)
        assertTrue(engine.state.value.isAlarmRinging)

        // Complete Mission 05: Drink Water -> alarm stops immediately
        val allDone = engine.confirmManualMission(8_000L)
        assertTrue(allDone)
        assertTrue(engine.state.value.isAllCompleted)
        assertFalse(engine.state.value.isAlarmRinging)
        assertEquals(5, engine.state.value.completedCount)
    }

    @Test
    fun `non-strict mode allows explicit dismissal`() {
        val engine = MissionEngine()
        engine.startMissionSession(
            pushUpTarget = 10,
            squatTarget = 20,
            strictMode = false,
            isTestRun = true
        )

        assertTrue(engine.canDismissWithoutCompleting())
        assertTrue(engine.dismissIfAllowed())
        assertFalse(engine.state.value.isAlarmRinging)
    }
}
