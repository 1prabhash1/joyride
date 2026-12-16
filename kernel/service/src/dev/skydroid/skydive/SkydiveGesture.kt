package dev.skydroid.skydive

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.SystemClock
import org.json.JSONObject

/** Buffer a desktop drag until release, so a cancelled preview never taps. */
internal class SkydiveGesture(private val ax: SkydiveWindows, private val screen: Rect,
    private val overlay: SkydiveOverlays) {
    private var drag: Path? = null
    private var down = 0L
    fun cancel() { drag = null }
    fun apply(method: String, p: JSONObject, width: Int, height: Int, done: (Boolean) -> Unit) {
        val sx = screen.width().toFloat() / width
        val sy = screen.height().toFloat() / height
        val x = p.optInt("x", p.optInt("from_x", -1)) * sx
        val y = p.optInt("y", p.optInt("from_y", -1)) * sy
        if (!screen.contains(x.toInt(), y.toInt())) return done(false)
        val phase = p.optString("phase")
        overlay.point(x, y, method == "click" || phase == "down" || (method == "drag" && phase.isEmpty()))
        val path = Path().apply { moveTo(x, y) }
        when (method) {
            "skydive_cursor" -> done(true)
            "click" -> run(path, if (p.optString("mouse_button") == "right") 600 else 45, done)
            "drag" -> when (phase) {
                "down" -> { drag = path; down = SystemClock.uptimeMillis(); done(true) }
                "move" -> { drag?.lineTo(x, y); done(drag != null) }
                "up" -> {
                    val held = drag ?: return done(false)
                    drag = null
                    run(held, (SystemClock.uptimeMillis() - down).coerceIn(80, 800), done)
                }
                "" -> {
                    val endX = p.getInt("to_x") * sx
                    val endY = p.getInt("to_y") * sy
                    path.lineTo(endX, endY)
                    overlay.point(endX, endY, false, 200)
                    run(path, 200, done)
                }
                else -> done(false)
            }
            else -> done(false)
        }
    }
    private fun run(path: Path, duration: Long, done: (Boolean) -> Unit) {
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, duration)).build()
        val callback = object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(description: GestureDescription) = done(true)
            override fun onCancelled(description: GestureDescription) = done(false)
        }
        if (!ax.dispatchGesture(gesture, callback, null)) done(false)
    }
}
