package inc.`fun`.joyride

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Dynamic "3. What leaves your phone" card synchronized with the active ModelProvider.
 */
internal class PrivacyCard(context: Context) : LinearLayout(context) {
    private val detail = TextView(context)
    private val destination = TextView(context)

    init {
        orientation = VERTICAL
        val pad = dp(20)
        setPadding(pad, pad, pad, pad)
        background = GradientDrawable().apply {
            setColor(Color.parseColor("#242529"))
            cornerRadius = dp(24).toFloat()
        }

        addView(TextView(context).apply {
            text = "3. What leaves your phone"
            setTextColor(Color.WHITE)
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
        })

        detail.apply {
            setTextColor(Color.parseColor("#D1D5DB"))
            textSize = 14f
        }
        addView(detail, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })

        destination.apply {
            setTextColor(Color.parseColor("#9CA3AF"))
            textSize = 12f
        }
        addView(destination, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })
    }

    fun update(selection: ModelSelection) {
        detail.text = selection.provider.privacySummary
        destination.text = if (selection.provider == ModelProvider.DEMO) {
            "Network egress: None"
        } else {
            "Destination: ${selection.resolvedEndpoint}"
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
