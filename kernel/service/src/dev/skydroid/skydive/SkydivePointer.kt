package dev.skydroid.skydive

import android.content.Context
import android.graphics.*
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout

/** The fingertip, pulse and injected touch all share the same screen coordinate.
 * Only the images move. Gesture delivery never waits for an animation. */
internal class SkydivePointer(context: Context) : FrameLayout(context) {
    private val d = resources.displayMetrics.density
    private val glide = PathInterpolator(.2f, 0f, .15f, 1f)
    private val ink = 0xff161522.toInt()
    private var placed = false
    private val hand = object : View(context) {
        private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        // A raised index finger, anchored at (14, 4) in a 44dp square.
        private val outline = Path().apply {
            moveTo(10f, 23f)
            lineTo(10f, 8f)
            cubicTo(10f, 2.7f, 18f, 2.7f, 18f, 8f)
            lineTo(18f, 15f)
            cubicTo(20f, 12f, 25f, 13f, 25f, 17f)
            cubicTo(27f, 14f, 32f, 15f, 32f, 19f)
            cubicTo(35f, 16.5f, 39f, 18f, 39f, 22f)
            lineTo(39f, 26f)
            cubicTo(39f, 35f, 33f, 40f, 25f, 40f)
            cubicTo(19f, 40f, 16f, 39f, 12f, 35f)
            lineTo(4.6f, 27f)
            cubicTo(.9f, 22.7f, 6.5f, 18.6f, 10f, 23f)
            close()
        }
        override fun onDraw(c: Canvas) {
            c.scale(d, d)
            pen.style = Paint.Style.STROKE
            pen.strokeWidth = 6f
            pen.color = Color.WHITE
            c.drawPath(outline, pen)
            pen.color = ink
            pen.strokeWidth = 3f
            c.drawPath(outline, pen)
            pen.style = Paint.Style.FILL
            pen.color = Color.WHITE
            c.drawPath(outline, pen)
            pen.strokeWidth = 2f
            pen.color = ink
            for (i in 0..2) {
                val x = 18f + i * 7f
                c.drawLine(x, 15f + i*2f, x, 21f + i, pen)
            }
            c.drawLine(9.8f, 23f, 13f, 26f, pen)
        }
    }
    private val pulse = object : View(context) {
        private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        override fun onDraw(canvas: Canvas) {
            pen.color = ink
            pen.strokeWidth = 5 * d
            canvas.drawCircle(width/2f, height/2f, 27*d, pen)
            pen.color = Color.WHITE
            pen.strokeWidth = 3 * d
            canvas.drawCircle(width/2f, height/2f, 27*d, pen)
        }
    }
    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(pulse, (62*d).toInt(), (62*d).toInt())
        addView(hand, (44*d).toInt(), (44*d).toInt())
        hand.pivotX = 14 * d
        hand.pivotY = 4 * d
        clear()
    }

    fun clear() {
        placed = false
        hand.animate().cancel()
        pulse.animate().cancel()
        hand.alpha = 0f
        pulse.alpha = 0f
    }

    fun point(x: Float, y: Float, press: Boolean = false, travelMs: Long = 100) {
        val left = x - hand.pivotX
        val top = y - hand.pivotY
        val sx = if (x + 30*d > width) -1f else 1f
        val sy = if (y + 41*d > height) -1f else 1f
        hand.animate().cancel()
        hand.alpha = 1f
        hand.scaleX = sx
        hand.scaleY = sy
        if (press || !placed) {
            hand.translationX = left
            hand.translationY = top
        } else {
            hand.animate().translationX(left).translationY(top)
                .setDuration(travelMs).setInterpolator(glide).start()
        }
        placed = true
        if (!press) return
        pulse.animate().cancel()
        pulse.translationX = x - 31*d
        pulse.translationY = y - 31*d
        pulse.alpha = 1f
        pulse.scaleX = .25f
        pulse.scaleY = .25f
        pulse.animate().scaleX(1f).scaleY(1f).alpha(0f).setDuration(310).start()
        hand.scaleX = sx * .82f
        hand.scaleY = sy * .74f
        hand.animate().scaleX(sx).scaleY(sy).setDuration(190)
            .setInterpolator(android.view.animation.OvershootInterpolator(2f)).start()
    }
}
