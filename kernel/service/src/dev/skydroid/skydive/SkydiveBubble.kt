package dev.skydroid.skydive

import android.graphics.drawable.GradientDrawable
import kotlin.math.roundToInt

/** Shared by the live messages and the captions painted onto the annotation layer. */
internal class SkydiveBubble(private val density: Float) : GradientDrawable() {
    val side = (18 * density).roundToInt()
    val vertical = (12 * density).roundToInt()
    val lineGap = 5 * density

    init {
        setColor(0xf2000000.toInt())
        setStroke(1, 0x1affffff)
        setPadding(side, vertical, side, vertical)
    }

    fun fit(lines: Int, height: Int) {
        cornerRadius = if (lines == 1) height / 2f else minOf(24 * density, height / 3f)
    }
}
