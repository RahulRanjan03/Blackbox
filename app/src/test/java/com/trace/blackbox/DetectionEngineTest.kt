package com.trace.blackbox

import com.trace.blackbox.domain.model.SensorEventType
import com.trace.blackbox.emergency.DetectionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DetectionEngineTest {

    private lateinit var engine: DetectionEngine

    @Before
    fun setUp() {
        engine = DetectionEngine(DetectionEngine.Sensitivity.MEDIUM)
    }

    @Test
    fun normalWalkingMotion_producesNoAnomaly() {
        // Normal walking: 9.8 m/s² gravity + minor 1-2 m/s² steps
        for (i in 0 until 30) {
            val t = 1000L + (i * 200)
            val result = engine.processSensorSample(
                timestamp = t,
                accelX = 0.5f,
                accelY = 1.0f,
                accelZ = 9.8f + (1.2f * kotlin.math.sin(i * 0.8).toFloat())
            )
            assertFalse("Walking motion should not trigger anomaly", result.isAnomaly)
            assertNull("Normal motion should not infer emergency type", result.inferredType)
            assertTrue("Confidence should be low for normal motion", result.confidenceScore <= 0.30f)
        }
    }

    @Test
    fun severeCrashSequence_triggersCrashSuspectedWithHighConfidence() {
        val baseTime = 10000L

        // Phase 1: Pre-crash motion
        engine.processSensorSample(baseTime, 1.0f, 2.0f, 9.8f)

        // Phase 2: High-G impact (42 m/s² > 26 m/s² threshold) + gyro roll (8 rad/s > 4.5 threshold)
        val impactTime = baseTime + 500
        engine.processSensorSample(
            timestamp = impactTime,
            accelX = 25.0f,
            accelY = 30.0f,
            accelZ = 18.0f, // Magnitude ~42.9 m/s²
            gyroX = 5.0f,
            gyroY = 6.0f,
            gyroZ = 2.0f  // Gyro magnitude ~8.06 rad/s
        )

        // Phase 3: Post-impact immobility (2500ms after impact, within 1500-8000ms window)
        // Feed 20 near-zero variance samples
        var finalResult: DetectionEngine.DetectionResult? = null
        for (i in 0 until 20) {
            val t = impactTime + 2000L + (i * 100)
            finalResult = engine.processSensorSample(
                timestamp = t,
                accelX = 0.05f,
                accelY = 0.02f,
                accelZ = 9.8f
            )
        }

        assertNotNull(finalResult)
        assertTrue("Crash sequence with post-impact immobility must trigger anomaly", finalResult!!.isAnomaly)
        assertEquals("Confidence should reach maximum 0.95 for multi-signal crash", 0.95f, finalResult.confidenceScore, 0.01f)
        assertEquals("Inferred type should be CRASH_SUSPECTED", SensorEventType.CRASH_SUSPECTED, finalResult.inferredType)
    }

    @Test
    fun sensitivitySettings_differInThresholds() {
        val lowEngine = DetectionEngine(DetectionEngine.Sensitivity.LOW)
        val highEngine = DetectionEngine(DetectionEngine.Sensitivity.HIGH)

        // 22 m/s² impact: above HIGH threshold (20 m/s²) but below LOW threshold (32 m/s²)
        val resLow = lowEngine.processSensorSample(1000L, 12f, 15f, 10f) // mag ~21.7 m/s²
        val resHigh = highEngine.processSensorSample(1000L, 12f, 15f, 10f)

        // High sensitivity should have recorded the spike signals; Low sensitivity should not
        assertTrue(
            "HIGH sensitivity should detect spike at 21.7 m/s²",
            resHigh.contributingSignals.any { it.contains("High acceleration spike") }
        )
        assertFalse(
            "LOW sensitivity should ignore spike at 21.7 m/s²",
            resLow.contributingSignals.any { it.contains("High acceleration spike") }
        )
    }

    @Test
    fun reset_clearsInternalBufferAndSignals() {
        // Trigger a peak
        engine.processSensorSample(1000L, 35.0f, 0f, 0f)

        // Reset
        engine.reset()

        // Send normal sample
        val res = engine.processSensorSample(2000L, 0f, 0f, 9.8f)
        assertFalse(res.isAnomaly)
        assertEquals(0, res.contributingSignals.size)
    }
}

