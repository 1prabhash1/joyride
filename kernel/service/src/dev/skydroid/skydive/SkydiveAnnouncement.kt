package dev.skydroid.skydive

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import dev.skydroid.R
import kotlin.math.roundToInt

/** A transient message below Stop. Replacing the message starts a fresh reading interval. */
internal class SkydiveAnnouncement(context: Context, private val durationMs: Long) : LinearLayout(context) {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()
    private val words = TextView(context).apply {
        maxLines = 5
        ellipsize = TextUtils.TruncateAt.END
        textSize = 16f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(Color.WHITE)
        includeFontPadding = false
        setLineSpacing(dp(2).toFloat(), 1f)
    }
    private val expiry = Runnable { dismiss() }

    init {
        visibility = INVISIBLE
        gravity = Gravity.CENTER_VERTICAL
        elevation = dp(6).toFloat()
        background = GradientDrawable().apply {
            setColor(0xf5181920.toInt())
            cornerRadius = dp(22).toFloat()
            setStroke(dp(1), 0x40ffffff)
        }
        setPadding(dp(13), dp(12), dp(17), dp(12))
        addView(ImageView(context).apply {
            setImageResource(R.drawable.cursor)
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }, dp(24), dp(24))
        addView(words, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = dp(8) })
    }

    fun show(value: String): Boolean {
        if (!isAttachedToWindow || value.isBlank() || value.length > 8192) return false
        words.text = value.trim()
        removeCallbacks(expiry)
        if (visibility != VISIBLE) {
            visibility = VISIBLE
            alpha = 0f
            translationY = -dp(8).toFloat()
            animate().alpha(1f).translationY(0f).setDuration(140).start()
        }
        postDelayed(expiry, durationMs)
        return true
    }

    fun dismiss() {
        removeCallbacks(expiry)
        animate().cancel()
        visibility = INVISIBLE
        words.text = null
    }

    override fun onDetachedFromWindow() {
        dismiss()
        super.onDetachedFromWindow()
    }
}
