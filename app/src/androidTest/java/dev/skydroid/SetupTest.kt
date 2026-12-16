package dev.skydroid

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.skydroid.skydive.SkydiveWindows
import org.junit.Assert.*
import org.junit.Assume.assumeFalse
import org.junit.Test

class SetupTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val setup = context.getSharedPreferences("setup", Context.MODE_PRIVATE)
    private val account = context.getSharedPreferences("account", Context.MODE_PRIVATE)

    // Simulate only the presence of an account. No browser, network, access grant or projection.
    private fun withSetup(welcomed: Boolean, signedIn: Boolean, finished: Boolean = false, body: () -> Unit) {
        assumeFalse(account.contains("session"))
        val saved = setup.all
        try {
            setup.edit().putBoolean("welcomed", welcomed).putBoolean("finished", finished).commit()
            if (signedIn) account.edit().putString("session", "test-only").commit()
            body()
        } finally {
            if (account.getString("session", null) == "test-only") account.edit().remove("session").commit()
            val editor = setup.edit().remove("welcomed").remove("finished")
            for (key in listOf("welcomed", "finished")) (saved[key] as? Boolean)?.let { editor.putBoolean(key, it) }
            editor.commit()
        }
    }

    private fun View.descendants(): Sequence<View> = sequence {
        yield(this@descendants)
        if (this@descendants is ViewGroup) {
            for (i in 0 until childCount) yieldAll(getChildAt(i).descendants())
        }
    }

    private fun MainActivity.controls() = window.decorView.descendants().filter { it.isShown }
    private fun MainActivity.button(name: String) = controls().filterIsInstance<Button>().single { it.text == name }
    private fun ActivityScenario<MainActivity>.awaitText(text: String) {
        val deadline = SystemClock.uptimeMillis() + 4000
        while (SystemClock.uptimeMillis() < deadline) {
            var found = false
            onActivity { a -> found = a.controls().filterIsInstance<TextView>().any { it.text == text } }
            if (found) return
            SystemClock.sleep(40)
        }
        fail("Never saw $text")
    }

    @Test fun openingThePackageSurvivesRecreationAndRequiresSignIn() = withSetup(false, false) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { a ->
                val pouch = a.controls().single { it.contentDescription == "Open the foil pouch to meet Skye" }
                assertTrue(pouch.performClick())
            }
            scenario.recreate()
            scenario.awaitText("Hi, I'm Skye.")
            scenario.awaitText("You can ask me to do anything on your phone and I can do it... really, really fast.")
            scenario.onActivity { it.button("Next").performClick() }
            scenario.awaitText("I'm powered by ChatGPT")
            scenario.awaitText("While in use, SkyDroid shares microphone and screen input with ChatGPT.")
            scenario.awaitText("Sign in with ChatGPT")
            scenario.onActivity { a ->
                assertEquals(1, a.controls().filterIsInstance<Button>().count())
                a.controls().single { it.contentDescription == "Back" }.performClick()
                assertTrue(a.button("Next").isShown)
            }
        }
    }

    @Test fun skipPersistsAndStartCanRecoverAccess() = withSetup(true, true) {
        assumeFalse(SkydiveWindows.instance != null)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.awaitText("I can use any app you ask me to")
            scenario.awaitText("Turn on SkyDroid Controls to let Skye use any apps you have installed.")
            scenario.onActivity { it.button("Skip for now").performClick() }
            scenario.awaitText("Start")
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { a ->
                assertTrue(setup.getBoolean("finished", false))
                assertEquals(1, a.controls().filterIsInstance<Button>().count())
                assertTrue(a.controls().none { it is EditText })
                val start = a.button("Start")
                assertEquals("Start Skydroid with voice", start.contentDescription)
                assertTrue(start.isLongClickable)
                start.performClick()
                assertTrue(a.button("Enable app access").isEnabled)
                a.button("Skip for now").performClick()
                assertTrue(a.button("Start").isEnabled)
            }
        }
    }

    @Test fun longPressKeepsTypingAndTheDraftOffTheMainScreen() = withSetup(true, true, true) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            fun dialog() = WindowInspector.getGlobalWindowViews().asSequence()
                .drop(1).flatMap { it.descendants() }
            fun openEditor() {
                scenario.onActivity { a -> assertTrue(a.button("Start").performLongClick()) }
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
                scenario.onActivity {
                    val option = dialog().filterIsInstance<TextView>().single { it.text == "Type a task" }
                    val list = option.parent as android.widget.ListView
                    list.performItemClick(option, list.getPositionForView(option), 0)
                }
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            }
            openEditor()
            scenario.onActivity {
                val input = dialog().filterIsInstance<EditText>().single()
                val submit = dialog().filterIsInstance<Button>().single { it.text == "Start" }
                submit.performClick()
                assertNotNull(input.error)
                input.setText("Show the stopwatch")
                dialog().filterIsInstance<Button>().single { it.text == "Cancel" }.performClick()
            }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            openEditor()
            scenario.onActivity {
                assertEquals("Show the stopwatch", dialog().filterIsInstance<EditText>().single().text.toString())
            }
        }
    }

    @Test fun widgetRequestsOneCellAndUsesTheSameAccessGate() = withSetup(true, true, true) {
        assumeFalse(SkydiveWindows.instance != null)
        val provider = AppWidgetManager.getInstance(context).installedProviders
            .single { it.provider.packageName == context.packageName }
        assertEquals(1, provider.targetCellWidth)
        assertEquals(1, provider.targetCellHeight)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { a ->
                val widget = StartWidget().views(a).apply(a, FrameLayout(a))
                assertTrue(widget.performClick())
            }
            scenario.awaitText("Enable app access")
            scenario.onActivity { it.button("Skip for now").performClick() }
            scenario.recreate()
            scenario.onActivity { assertTrue(it.button("Start").isEnabled) }
        }
    }
}
