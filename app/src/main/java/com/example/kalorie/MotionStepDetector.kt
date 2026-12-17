package com.example.kalorie

import kotlin.math.sqrt

internal class MotionStepDetector {
    private var baseline = 0f
    private var previousTime = -1L
    private var lastStep = -1L
    private var ready = true

    fun sample(timeNs: Long, x: Float, y: Float, z: Float): Int {
        // Długość wektora jest niezależna od orientacji telefonu.
        val magnitude = sqrt(x * x + y * y + z * z)
        if (!magnitude.isFinite()) return 0
        val elapsed = timeNs - previousTime
        previousTime = timeNs
        if (elapsed <= 0 || elapsed > 1_000_000_000L || baseline == 0f) {
            baseline = magnitude
            ready = true
            return 0
        }
        val deviation = magnitude - baseline
        baseline += deviation * (elapsed / (600_000_000f + elapsed))
        // Po impulsie czekamy na powrót do poziomu spoczynkowego.
        if (deviation < 0.4f) ready = true
        if (!ready || deviation < 1.6f) return 0
        ready = false
        if (lastStep >= 0 && timeNs - lastStep < 280_000_000L) return 0
        lastStep = timeNs
        return 1
    }
}
