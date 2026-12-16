package dev.skydroid.skydive

import org.junit.Assert.*
import org.junit.Test

class VoiceBarsTest {
    private val silence = DoubleArray(VoiceSpectrum.BANDS)
    private val peak = doubleArrayOf(0.0, 0.0, 1.0, 0.0, 0.0)

    @Test fun briefPeakRisesSmoothlyAndSettlesInSilence() {
        val bars = VoiceBars()
        assertFalse(bars.level(silence, 0))
        assertTrue(bars.level(peak, 1000))
        assertEquals(0f, bars.heights[2], 0f)
        assertTrue(bars.advance(1016))
        assertTrue(bars.heights[2] in 0.01f..0.2f)
        bars.advance(1040)
        val atRelease = bars.heights[2]
        // One 40 ms sample. Reversing the target should preserve the upward velocity.
        assertFalse(bars.level(silence, 1040))
        assertTrue(bars.advance(1056))
        assertTrue(bars.heights[2] > atRelease)
        assertTrue(bars.advance(1120))
        assertTrue(bars.heights[2] < atRelease)
        assertFalse(bars.advance(1400))
        assertTrue(bars.heights.all { it == 0f })
        assertFalse(bars.level(silence, 1440))
    }

    @Test fun motionIsIndependentOfDisplayFrameRate() {
        fun sample(interval: Long): FloatArray {
            val bars = VoiceBars()
            bars.level(doubleArrayOf(1.0, .5, 0.0, .25, .75), 0)
            for (ms in 1L..128L) {
                if (ms == 40L) bars.level(doubleArrayOf(1.0, .5, 0.0, 1.0, 0.0), ms)
                if (ms % interval == 0L) bars.advance(ms)
            }
            return bars.heights
        }
        val heights = sample(16)
        assertArrayEquals(heights, sample(8), .0001f)
        assertArrayEquals(heights, sample(32), .0001f)
        assertTrue(heights[0] in 0.8f..0.99f)
        assertEquals(heights[0] / 2, heights[1], .0001f)
        assertEquals(0f, heights[2], 0f)
    }

    @Test fun steadyLevelsStopRequestingFramesAndRestartAfterIdle() {
        val bars = VoiceBars()
        bars.level(peak, 0)
        for (ms in 16L..320L step 16) {
            bars.advance(ms)
            assertTrue(bars.heights[2] in 0f..1f)
        }
        assertEquals(1f, bars.heights[2], 0f)
        assertFalse(bars.advance(336))
        assertFalse(bars.level(peak, 360))
        assertTrue(bars.level(silence, 5000))
        assertTrue(bars.advance(5016))
        assertTrue(bars.heights[2] in 0.8f..0.99f)
    }
}
