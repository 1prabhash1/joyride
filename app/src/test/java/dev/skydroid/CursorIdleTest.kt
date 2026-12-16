package dev.skydroid.skydive

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CursorIdleTest {
    @Test fun rocksSmoothlyAcrossTheLoopAndResetsWhenHidden() {
        val idle = CursorIdle()
        assertEquals(0f, idle.angle(0), 0f)
        assertTrue(abs(idle.angle(600)) > 5f)
        for (ms in 500L..5000L) {
            assertTrue(abs(idle.angle(ms)) < 8f)
            assertTrue(abs(idle.angle(ms) - idle.angle(ms - 1)) < .03f)
        }
        idle.move(5000, 200)
        idle.reset()
        assertEquals(0f, idle.angle(0), 0f)
        assertEquals(CursorIdle().angle(600), idle.angle(600), 0f)
    }

    @Test fun glidesAndTapsEaseOutAndBackEvenWhenInterrupted() {
        val idle = CursorIdle()
        fun move(at: Long, duration: Long) {
            val pose = idle.angle(at)
            val previous = idle.angle(at - 1)
            idle.move(at, duration)
            assertEquals(pose, idle.angle(at), 0f)
            assertEquals(pose - previous, idle.angle(at + 1) - pose, .002f)
        }
        move(550, 200)
        assertTrue(abs(idle.angle(625)) in 2f..5f)
        move(625, 190)
        assertEquals(0f, idle.angle(700), 0f)
        assertEquals(0f, idle.angle(1000), 0f)
        move(1300, 100)
        assertEquals(0f, idle.angle(1500), 0f)
        assertTrue(abs(idle.angle(1650)) < .02f)
        assertTrue(abs(idle.angle(2100)) > 5f)
    }
}
