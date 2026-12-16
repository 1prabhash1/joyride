package dev.skydroid.skydive

import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.view.WindowManager.LayoutParams.*
import android.widget.TextView

internal class SkydiveOverlays(private val ax: SkydiveWindows, stop: () -> Unit) : AutoCloseable {
    private val wm = ax.getSystemService(WindowManager::class.java)!!
    private fun dp(v: Int) = (v * ax.resources.displayMetrics.density).toInt()
    private fun shape(fill: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(32).toFloat()
    }
    private fun layout(w: Int, h: Int, flags: Int) = WindowManager.LayoutParams(w, h, TYPE_ACCESSIBILITY_OVERLAY,
        FLAG_NOT_FOCUSABLE or FLAG_LAYOUT_IN_SCREEN or flags, PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        setFitInsetsTypes(0)
        layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }
    private val button = TextView(ax).apply {
        text = "■   Stop   ·   Connecting"
        textSize = 13f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        setPadding(dp(14), 0, dp(14), 0)
        maxWidth = dp(310)
        isSingleLine = true
        ellipsize = android.text.TextUtils.TruncateAt.END
        background = shape(0xffbc1933.toInt())
        filterTouchesWhenObscured = true
        setOnClickListener { stop() }
    }
    private val dot = View(ax).apply {
        background = shape(0xe23562fa.toInt()).apply { setStroke(dp(2), Color.WHITE) }
    }
    private val pointer = layout(dp(18), dp(18), FLAG_NOT_TOUCHABLE)
    init {
        wm.addView(button, layout(WRAP_CONTENT, dp(36), FLAG_KEEP_SCREEN_ON).apply { x=dp(8); y=dp(4) })
    }
    fun label(value: String) { button.text = "■   Stop   ·   " + value.take(60) }
    fun point(x: Float, y: Float) {
        pointer.x = x.toInt() - dp(9)
        pointer.y = y.toInt() - dp(9)
        if (dot.parent == null) wm.addView(dot, pointer) else wm.updateViewLayout(dot, pointer)
    }
    override fun close() {
        if (dot.parent != null) wm.removeViewImmediate(dot)
        if (button.parent != null) wm.removeViewImmediate(button)
    }
}
