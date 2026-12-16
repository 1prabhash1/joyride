package dev.skydroid.skydive

import android.content.Context
import android.graphics.*
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import dev.skydroid.R

/** The cursor tip, pulse and injected touch all share the same screen coordinate.
 * Only the images move. Gesture delivery never waits for an animation. */
internal class SkydivePointer(context: Context) : FrameLayout(context) {
    private val d = resources.displayMetrics.density
    private val glide = PathInterpolator(.2f, 0f, .15f, 1f)
    private val ink = 0xff161522.toInt()
    // A visual position only. Input authorization and gesture coordinates belong to the current window.
    private var destination: PointF? = null
    private var available = false
    // The rounded tip of the rendered cursor is at (4, 4) inside its 44 dp box.
    private val cursor = ImageView(context).apply {
        setImageResource(R.drawable.cursor)
        setLayerType(LAYER_TYPE_SOFTWARE, Paint().apply {
            setShadowLayer(2.5f*d, 0f, 1f*d, 0xbd10142c.toInt())
        })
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
        addView(cursor, (44*d).toInt(), (44*d).toInt())
        cursor.pivotX = 4 * d
        cursor.pivotY = 4 * d
        targetChanged(false)
    }

    fun targetChanged(available: Boolean) {
        this.available = available
        pulse.animate().cancel()
        pulse.alpha = 0f
        if (available) {
            showIfReady()
        } else {
            cursor.animate().cancel()
            cursor.alpha = 0f
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        showIfReady()
    }

    private fun showIfReady() {
        if (!available || cursor.alpha != 0f || width == 0 || height == 0) return
        // Park clear of the Stop control and the center of the screen until the first move.
        val last = destination
        point(last?.x ?: width * .78f, last?.y ?: height * .20f)
    }

    fun point(x: Float, y: Float, press: Boolean = false, travelMs: Long = 100) {
        if (!available) return
        val moved = destination?.equals(x, y) != true
        if (moved) destination = PointF(x, y)
        if (width == 0 || height == 0) return
        val left = x - cursor.pivotX
        val top = y - cursor.pivotY
        val sx = if (x + 41*d > width) -1f else 1f
        val sy = if (y + 41*d > height) -1f else 1f
        // A move and its click often arrive before the same display frame. Scale independently
        // so the click never cancels the trip to the point or delays the injected gesture.
        if (moved || cursor.alpha == 0f) {
            cursor.animate().cancel()
            cursor.scaleX = sx
            cursor.scaleY = sy
            if (cursor.alpha == 0f) {
                cursor.translationX = left
                cursor.translationY = top
                cursor.alpha = 1f
            } else {
                cursor.animate().translationX(left).translationY(top)
                    .setDuration(travelMs).setInterpolator(glide).start()
            }
        }
        if (!press) return
        pulse.animate().cancel()
        pulse.translationX = x - 31*d
        pulse.translationY = y - 31*d
        pulse.alpha = 1f
        pulse.scaleX = .25f
        pulse.scaleY = .25f
        pulse.animate().scaleX(1f).scaleY(1f).alpha(0f).setDuration(310).start()
        cursor.scaleX = sx * .82f
        cursor.scaleY = sy * .74f
        cursor.animate().scaleX(sx).scaleY(sy).setDuration(190)
            .setInterpolator(android.view.animation.OvershootInterpolator(2f)).start()
    }
}
