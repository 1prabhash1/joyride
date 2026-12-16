package dev.skydroid.skydive

import kotlin.math.abs
import kotlin.math.exp

/** Display-only springs for the five speech bands. All times use the UI animation clock. */
internal class VoiceBars {
    val heights = FloatArray(VoiceSpectrum.BANDS)
    private val targets = FloatArray(heights.size)
    private val velocities = FloatArray(heights.size)
    private var lastUpdate = -1L

    /** Request a first frame only when a resting meter needs to move. */
    fun level(bands: DoubleArray, nowMs: Long): Boolean {
        // Audio arrives between frames. Follow the old targets up to this sample's time.
        advance(nowMs)
        var changed = false
        for (i in targets.indices) {
            val next = bands[i].toFloat()
            // Ignore tiny fluctuations, but always let silence bring a bar back to zero.
            if (abs(next - targets[i]) >= .04f || (next == 0f && targets[i] != 0f)) {
                targets[i] = next
                changed = true
            }
        }
        if (!changed || lastUpdate >= 0) return false
        lastUpdate = nowMs
        return true
    }

    /** Return whether another display frame is needed. */
    fun advance(nowMs: Long): Boolean {
        if (lastUpdate < 0) return false
        if (nowMs <= lastUpdate) return true
        // Exact critically damped spring in 32 ms time units. A step reaches 90% in ~125 ms.
        val dt = (nowMs - lastUpdate) / 32f
        val decay = exp(-dt)
        var moving = false
        for (i in heights.indices) {
            val offset = heights[i] - targets[i]
            val step = (velocities[i] + offset) * dt
            val next = (offset + step) * decay
            val velocity = (velocities[i] - step) * decay
            if (abs(next) < .005f && abs(velocity) < .005f) {
                heights[i] = targets[i]
                velocities[i] = 0f
            } else {
                heights[i] = targets[i] + next
                velocities[i] = velocity
                moving = true
            }
        }
        lastUpdate = if (moving) nowMs else -1L
        return moving
    }
}
