package dev.skydroid

import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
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
                val toggle = action("Use keyboard")
                val submit = action("Start")
                assertEquals("Start Skydroid with voice", submit.contentDescription)
                assertFalse(prompt.isShown)
                assertTrue(submit.isShown)
                toggle.performClick()
                assertTrue(prompt.isShown)
                assertEquals("Start typed task", submit.contentDescription)
                assertFalse(submit.isEnabled)
                prompt.setText("Show the stopwatch")
                toggle.performClick()
                assertFalse(prompt.isShown)
                assertEquals("Start Skydroid with voice", submit.contentDescription)
                toggle.performClick()
                assertEquals("Show the stopwatch", prompt.text.toString())
            }
        }
    }
}
