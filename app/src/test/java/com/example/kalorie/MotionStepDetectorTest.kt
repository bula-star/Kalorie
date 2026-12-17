package com.example.kalorie

import org.junit.Assert.assertEquals
import org.junit.Test

class MotionStepDetectorTest {
    @Test fun stationaryAndRotation() {
        val detector = MotionStepDetector()
        repeat(100) {
            val y = if (it < 50) 9.8f else 0f
            assertEquals(0, detector.sample(it * 20_000_000L, 0f, y, 9.8f - y))
        }
    }

    @Test fun walkingWithRepeatedPeaks() {
        val detector = MotionStepDetector()
        val steps = (0 until 250).sumOf {
            val y = when (it % 25) {
                in 4..7, 11 -> 12.5f
                else -> 9.8f
            }
            detector.sample(it * 20_000_000L, 0f, y, 0.81f)
        }
        assertEquals(10, steps)
    }
}
