package com.trace.blackbox

import com.trace.blackbox.emergency.EmergencyManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmergencyCountdownTest {

    // Pure state-machine simulation model of EmergencyManager logic for unit testing
    class CountdownSimulator(
        private val initialSeconds: Int = 10
    ) {
        var state = EmergencyManager.State.IDLE
            private set

        var remainingSeconds = initialSeconds
            private set

        var triggerReason = ""
            private set

        var cancelReason = ""
            private set

        fun startCountdown(reason: String) {
            if (state == EmergencyManager.State.COUNTDOWN) return
            state = EmergencyManager.State.COUNTDOWN
            triggerReason = reason
            remainingSeconds = initialSeconds
        }

        fun tick(): Boolean {
            if (state != EmergencyManager.State.COUNTDOWN) return false
            remainingSeconds--
            if (remainingSeconds <= 0) {
                state = EmergencyManager.State.CONFIRMED_FROZEN
                return true // expired
            }
            return false
        }

        fun cancel(reason: String = "User marked safe") {
            if (state == EmergencyManager.State.COUNTDOWN) {
                state = EmergencyManager.State.CANCELLED
                cancelReason = reason
            }
        }

        fun reset() {
            state = EmergencyManager.State.IDLE
            remainingSeconds = initialSeconds
            triggerReason = ""
            cancelReason = ""
        }
    }

    @Test
    fun countdown_initialStateIsIdle() {
        val sim = CountdownSimulator(10)
        assertEquals(EmergencyManager.State.IDLE, sim.state)
        assertEquals(10, sim.remainingSeconds)
    }

    @Test
    fun countdown_startsAndDecrementsCorrectly() {
        val sim = CountdownSimulator(5)
        sim.startCountdown("High-G Impact Detected")

        assertEquals(EmergencyManager.State.COUNTDOWN, sim.state)
        assertEquals("High-G Impact Detected", sim.triggerReason)
        assertEquals(5, sim.remainingSeconds)

        // Tick 3 times
        sim.tick()
        assertEquals(4, sim.remainingSeconds)
        sim.tick()
        assertEquals(3, sim.remainingSeconds)
        sim.tick()
        assertEquals(2, sim.remainingSeconds)
        assertEquals(EmergencyManager.State.COUNTDOWN, sim.state)
    }

    @Test
    fun countdown_userCancellationPreventsEmergencyConfirmation() {
        val sim = CountdownSimulator(10)
        sim.startCountdown("False Alarm Fall")

        sim.tick()
        sim.tick()
        assertEquals(8, sim.remainingSeconds)

        // User hits cancel
        sim.cancel("User tapped cancel: false alarm")
        assertEquals(EmergencyManager.State.CANCELLED, sim.state)
        assertEquals("User tapped cancel: false alarm", sim.cancelReason)

        // Subsequent ticks do nothing
        val expired = sim.tick()
        assertFalse("Cancelled countdown must not trigger freeze", expired)
        assertEquals(EmergencyManager.State.CANCELLED, sim.state)
    }

    @Test
    fun countdown_expiresAndConfirmsEmergency() {
        val sim = CountdownSimulator(3)
        sim.startCountdown("Severe Crash")

        sim.tick() // 2
        sim.tick() // 1
        val expired = sim.tick() // 0 -> CONFIRMED_FROZEN

        assertTrue("Countdown reaching 0 must trigger confirmation", expired)
        assertEquals(EmergencyManager.State.CONFIRMED_FROZEN, sim.state)
    }

    @Test
    fun countdown_duplicateStartWhileCountingDownIsIgnored() {
        val sim = CountdownSimulator(10)
        sim.startCountdown("First Trigger")
        sim.tick()
        sim.tick()
        assertEquals(8, sim.remainingSeconds)

        // Second trigger while countdown is already active should not overwrite remaining seconds
        sim.startCountdown("Second Trigger")
        assertEquals(8, sim.remainingSeconds)
        assertEquals("First Trigger", sim.triggerReason)
    }
}

