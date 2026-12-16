package dev.skydroid.skydive

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import dev.skydroid.MainActivity
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class OverlayTest {
    @Test fun cursorPivotsOnTheTouchAndFlipsAtScreenEdges() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val size = View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY)
                for (x in listOf(10f, 790f)) for (y in listOf(10f, 790f)) {
                    val pointer = SkydivePointer(activity)
                    val cursor = pointer.getChildAt(1)
                    // A first move can arrive before WindowManager has laid out the overlay.
                    pointer.targetChanged(true)
                    pointer.point(x, y)
                    pointer.measure(size, size)
                    pointer.layout(0, 0, 800, 800)
                    assertEquals(x, cursor.x + cursor.pivotX, .001f)
                    assertEquals(y, cursor.y + cursor.pivotY, .001f)
                    assertEquals(x > 400, cursor.scaleX < 0)
                    assertEquals(y > 400, cursor.scaleY < 0)
                    assertEquals(1f, cursor.alpha, 0f)
                    pointer.targetChanged(false)
                    assertEquals(0f, cursor.alpha, 0f)
                }
            }
        }
    }

    @Test fun cursorGlidesThroughAnImmediateTapAndOnlyShowsOnEligibleWindows() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val laidOut = CountDownLatch(1)
            val arrived = CountDownLatch(1)
            lateinit var pointer: SkydivePointer
            scenario.onActivity { activity ->
                pointer = SkydivePointer(activity)
                assertEquals(0f, pointer.getChildAt(1).alpha, 0f)
                pointer.targetChanged(true)
                pointer.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> laidOut.countDown() }
                activity.addContentView(pointer, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            }
            assertTrue(laidOut.await(3, TimeUnit.SECONDS))
            val x = 80f
            val y = 210f
            scenario.onActivity {
                val cursor = pointer.getChildAt(1)
                assertEquals(1f, cursor.alpha, 0f)
                pointer.point(x, y)
                pointer.point(x, y, press = true)
                if (ValueAnimator.areAnimatorsEnabled()) assertTrue(cursor.x + cursor.pivotX > x)
                cursor.postOnAnimation(object : Runnable {
                    override fun run() {
                        if (abs(cursor.x + cursor.pivotX - x) < .001f &&
                            abs(cursor.y + cursor.pivotY - y) < .001f) arrived.countDown()
                        else if (cursor.isAttachedToWindow) cursor.postOnAnimation(this)
                    }
                })
            }
            assertTrue(arrived.await(3, TimeUnit.SECONDS))
            scenario.onActivity {
                val cursor = pointer.getChildAt(1)
                pointer.targetChanged(true)
                assertEquals(1f, cursor.alpha, 0f)
                pointer.targetChanged(false)
                pointer.point(25f, 30f)
                assertEquals(0f, cursor.alpha, 0f)
                pointer.targetChanged(true)
                assertEquals(1f, cursor.alpha, 0f)
                assertEquals(x, cursor.x + cursor.pivotX, .001f)
                assertEquals(y, cursor.y + cursor.pivotY, .001f)
            }
        }
    }

    @Test fun inkUsesTheEntireCapturedFrameIncludingSystemBars() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val bounds = activity.windowManager.maximumWindowMetrics.bounds
                val w = bounds.width()
                val h = bounds.height()
                val pictureHeight = (540.0 * h / w / 2).toInt() * 2
                val ink = SkydiveInk(activity)
                ink.layout(0, 0, w, h)
                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                val points = listOf(25 to pictureHeight/4, 270 to pictureHeight/2, 514 to pictureHeight-16)
                for ((x, y) in points) {
                    assertTrue(ink.add(JSONObject("""{"xy":[$x,$y],"size":4,"color":"blue"}"""), 540, pictureHeight))
                }
                ink.draw(canvas)
                for ((x, y) in points) {
                    assertEquals(0xff347aff.toInt(), bitmap.getPixel(x * w / 540, y * h / pictureHeight))
                }
                ink.clear()
                bitmap.recycle()
            }
        }
    }

    @Test fun announcementWrapsUpdatesAndClears() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val laidOut = CountDownLatch(1)
            lateinit var banner: SkydiveAnnouncement
            scenario.onActivity { activity ->
                banner = SkydiveAnnouncement(activity, 6500)
                activity.addContentView(banner, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
                banner.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> laidOut.countDown() }
                assertFalse(banner.show(" "))
                assertTrue(banner.show("Stopwatch ready"))
                assertTrue(banner.show("Tap Start to begin. ".repeat(25)))
            }
            assertTrue(laidOut.await(3, TimeUnit.SECONDS))
            scenario.onActivity { activity ->
                val words = banner.getChildAt(1) as TextView
                assertTrue(banner.isShown)
                assertTrue(banner.width in 1..activity.window.decorView.width)
                assertTrue(words.lineCount in 2..5)
                assertTrue(words.text.startsWith("Tap Start"))
                assertFalse(banner.isFocusable)
                assertFalse(banner.isClickable)
                banner.dismiss()
                assertEquals(View.INVISIBLE, banner.visibility)
                assertEquals("", words.text.toString())
            }
        }
    }
}
