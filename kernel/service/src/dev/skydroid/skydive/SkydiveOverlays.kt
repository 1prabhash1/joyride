package dev.skydroid.skydive

import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.view.*
import android.view.WindowManager.LayoutParams.*
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ProgressBar
import android.content.res.ColorStateList
import dev.skydroid.R
import org.json.JSONObject
import kotlin.math.roundToInt

/** Only the compact control row accepts touches. Artwork uses full-screen coordinates. */
internal class SkydiveOverlays(private val ax: SkydiveWindows, announcementMs: Long,
    stop: () -> Unit) : AutoCloseable {
    private val wm = ax.getSystemService(WindowManager::class.java)!!
    private fun dp(v: Int) = (v * ax.resources.displayMetrics.density).roundToInt()
    private fun shape(fill: Int, radius: Int = 32) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
    }
    private fun layout(w: Int, h: Int, flags: Int) = WindowManager.LayoutParams(w, h, TYPE_ACCESSIBILITY_OVERLAY,
        FLAG_NOT_FOCUSABLE or FLAG_LAYOUT_IN_SCREEN or flags, PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.START
        setFitInsetsTypes(0)
        layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }
    private val meter = object : View(ax) {
        private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        private val d = resources.displayMetrics.density
        private val bars = FloatArray(VoiceSpectrum.BANDS)
        private var active = false

        fun start(voice: Boolean) {
            active = true
            if (!voice) floatArrayOf(.25f, .55f, .95f, .55f, .25f).copyInto(bars)
            invalidate()
        }

        fun level(bands: DoubleArray) {
            if (!active) return
            var changed = false
            for (i in bars.indices) {
                val value = bands[i].toFloat()
                // Quick attack, short decay. A still meter should not force screen captures.
                val next = maxOf(value, bars[i] * .72f - .02f)
                if (kotlin.math.abs(next - bars[i]) >= .04f || (next == 0f && bars[i] != 0f)) {
                    bars[i] = next
                    changed = true
                }
            }
            if (changed) invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            canvas.translate(0f, height / 2f)
            canvas.scale(d, d)
            if (active) {
                pen.color = 0xffffd644.toInt()
                pen.strokeWidth = 2.5f
                for (i in bars.indices) {
                    val x = 2f + 4.2f * i
                    val h = .6f + 7.8f * bars[i]
                    canvas.drawLine(x, -h, x, h, pen)
                }
            }
            pen.color = 0xffff5a60.toInt()
            canvas.drawRoundRect(32f, -5f, 42f, 5f, 2.3f, 2.3f, pen)
        }
    }
    private val connecting = ProgressBar(ax, null, android.R.attr.progressBarStyleSmall).apply {
        indeterminateTintList = ColorStateList.valueOf(0xffffd644.toInt())
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val button = LinearLayout(ax).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = InsetDrawable(shape(0xff15151a.toInt()).apply {
            setStroke(dp(1), 0x55ffffff)
        }, 0, dp(6), 0, dp(6))
        setPadding(dp(14), dp(6), dp(15), dp(6))
        addView(ImageView(ax).apply {
            setImageResource(R.drawable.cursor)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(18), dp(18)).apply { marginEnd = dp(7) })
        addView(FrameLayout(ax).apply {
            addView(meter, MATCH_PARENT, MATCH_PARENT)
            addView(connecting, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER_VERTICAL or Gravity.START))
        }, dp(48), dp(22))
        addView(TextView(ax).apply {
            setText(R.string.stop)
            textSize = 14f
            includeFontPadding = false
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            isSingleLine = true
        })
        contentDescription = ax.getString(R.string.stop)
        stateDescription = ax.getString(R.string.connecting)
        filterTouchesWhenObscured = true
        setOnClickListener { stop() }
    }
    private val clear = TextView(ax).apply {
        text = "×"
        textSize = 23f
        contentDescription = ax.getString(R.string.clear_marks)
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        background = InsetDrawable(shape(0xf5181920.toInt()).apply {
            setStroke(dp(1), 0x66ffffff)
        }, dp(5))
        filterTouchesWhenObscured = true
        visibility = View.GONE
        setOnClickListener { clearArt() }
    }
    private val row = LinearLayout(ax).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(button, WRAP_CONTENT, MATCH_PARENT)
        addView(clear, dp(48), MATCH_PARENT)
    }
    private val banner = SkydiveAnnouncement(ax, announcementMs)
    private val ink = SkydiveInk(ax)
    private val pointer = SkydivePointer(ax)
    private val topInset = wm.maximumWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
        WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout()).top
    private val layer = FrameLayout(ax).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(ink, MATCH_PARENT, MATCH_PARENT)
        addView(pointer, MATCH_PARENT, MATCH_PARENT)
        addView(banner, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
            .apply { setMargins(dp(16), topInset + dp(50), dp(16), dp(48)) })
    }
    init {
        try {
            wm.addView(layer, layout(MATCH_PARENT, MATCH_PARENT, FLAG_NOT_TOUCHABLE))
            wm.addView(row, layout(WRAP_CONTENT, dp(48), FLAG_KEEP_SCREEN_ON).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = topInset
            })
        } catch (e: RuntimeException) {
            close()
            throw e
        }
    }

    fun connected(voice: Boolean) {
        button.stateDescription = ax.getString(if (voice) R.string.listening else R.string.working)
        connecting.visibility = View.GONE
        meter.start(voice)
    }

    fun level(bands: DoubleArray) = meter.level(bands)

    fun announce(value: String) = banner.show(value)

    fun draw(params: JSONObject, width: Int, height: Int): Boolean {
        if (!layer.isAttachedToWindow) return false
        if (params.optBoolean("clear")) {
            clearArt()
            return true
        }
        if (!ink.add(params, width, height)) return false
        showClear(true)
        return true
    }

    private fun clearArt() {
        ink.clear()
        showClear(false)
    }

    private fun showClear(visible: Boolean) {
        if (visible == (clear.visibility == View.VISIBLE)) return
        clear.visibility = if (visible) View.VISIBLE else View.GONE
        // Keep Stop centered while the row grows on one side.
        val params = row.layoutParams as WindowManager.LayoutParams
        val direction = if (row.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1
        params.x = if (visible) direction * dp(24) else 0
        wm.updateViewLayout(row, params)
    }

    fun point(x: Float, y: Float, press: Boolean, travelMs: Long = 100) {
        pointer.point(x, y, press, travelMs)
    }

    fun targetChanged(available: Boolean) {
        clearArt()
        pointer.targetChanged(available)
        banner.dismiss()
    }

    override fun close() {
        targetChanged(false)
        for (view in listOf(layer, row)) {
            if (view.parent != null) wm.removeViewImmediate(view)
        }
    }
}
