package dev.skydroid

import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.*
import org.junit.Test

class SetupTest {
    private fun View.descendants(): Sequence<View> = sequence {
        yield(this@descendants)
        if (this@descendants is ViewGroup) {
            for (i in 0 until childCount) yieldAll(getChildAt(i).descendants())
        }
    }

    @Test fun textModeRequiresAnExplicitChoiceAndKeepsTheDraft() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val controls = activity.window.decorView.descendants()
                fun action(name: String) = controls.filterIsInstance<Button>().single { it.text == name }
                val prompt = controls.filterIsInstance<EditText>().single()
                val voice = action("Voice")
                val text = action("Text")
                val submit = action("Start")
                val page = activity.window.decorView
                val selector = controls.filterIsInstance<RadioGroup>().single()
                fun measure() {
                    fun exact(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
                    val bounds = activity.windowManager.currentWindowMetrics.bounds
                    page.measure(exact(bounds.width()), exact(bounds.height()))
                    page.layout(0, 0, page.measuredWidth, page.measuredHeight)
                }
                measure()
                val top = selector.top
                val height = submit.height
                assertTrue(height > 0)
                assertTrue(submit.y < submit.top)
                assertEquals("Start Skydroid with voice", submit.contentDescription)
                assertFalse(prompt.isShown)
                assertTrue(submit.isShown)
                text.performClick()
                assertTrue(prompt.isShown)
                assertEquals("Start typed task", submit.contentDescription)
                assertFalse(submit.isEnabled)
                prompt.setText("Show the stopwatch")
                voice.performClick()
                assertFalse(prompt.isShown)
                assertEquals("Start Skydroid with voice", submit.contentDescription)
                text.performClick()
                assertEquals("Show the stopwatch", prompt.text.toString())
                measure()
                assertEquals(top, selector.top)
                assertEquals(height, submit.height)
                assertTrue(submit.top > prompt.bottom)
            }
        }
    }
}
