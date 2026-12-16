package dev.skydroid.skydive

import android.content.Context
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import org.json.JSONObject
import kotlin.math.ceil

/** Committed artwork is local to one focused window. No bitmap of the underlying app is kept. */
internal class SkydiveInk(context: Context) : View(context) {
    private val marks = ArrayDeque<(Canvas) -> Unit>()
    private val d = resources.displayMetrics.density
    private val safeTop = 44 * d

    fun clear() {
        if (marks.isEmpty()) return
        marks.clear()
        invalidate()
    }

    fun add(params: JSONObject, pictureWidth: Int, pictureHeight: Int): Boolean {
        if (width <= 0 || height <= safeTop || pictureWidth <= 0 || pictureHeight <= 0) return false
        val points = params.getJSONArray("xy")
        if (points.length() !in 2..8192 || points.length() % 2 != 0) return false
        val pixels = FloatArray(points.length()) { index ->
            val horizontal = index % 2 == 0
            val bound = if (horizontal) pictureWidth else pictureHeight
            val position = points.getInt(index)
            if (position !in 0 until bound) return false
            position.toFloat() / bound * (if (horizontal) width else height)
        }
        val size = params.getDouble("size").toFloat()
        if (!size.isFinite() || size <= 0f) return false
        val thickness = size.coerceIn(1f, 64f) * width / pictureWidth
        val name = params.optString("color")
        val color = when (name.lowercase()) {
            "blue" -> 0xff347aff.toInt()
            "red" -> 0xffff4451.toInt()
            "green" -> 0xff14bd79.toInt()
            else -> runCatching { Color.parseColor(name) or Color.BLACK }.getOrDefault(0xff347aff.toInt())
        }
        val text = params.optString("text")
        val mark = if (text.isEmpty()) {
            val stroke = Path().apply {
                moveTo(pixels[0], pixels[1])
                for (i in 2 until pixels.size step 2) lineTo(pixels[i], pixels[i+1])
            }
            if ((1 until pixels.size step 2).all { pixels[it] + thickness/2 <= safeTop }) return false
            pen(stroke, pixels, color, thickness)
        } else {
            if (pixels.size != 2 || text.isBlank() || text.length > 8192) return false
            caption(text, pixels[0], pixels[1], color, thickness)
        }
        if (marks.size >= 64) marks.removeFirst()
        marks.addLast(mark)
        invalidate()
        return true
    }

    private fun pen(path: Path, xy: FloatArray, tint: Int, thickness: Float): (Canvas) -> Unit {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            style = Paint.Style.STROKE
            color = tint
            strokeWidth = thickness
        }
        val rim = Paint(paint).apply {
            color = if (Color.luminance(tint) > .55f) 0x99000000.toInt() else 0xcaffffff.toInt()
            strokeWidth += 1.5f * d
        }
        return { canvas ->
            if (xy.size == 2) {
                canvas.drawPoint(xy[0], xy[1], rim)
                canvas.drawPoint(xy[0], xy[1], paint)
            } else {
                canvas.drawPath(path, rim)
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun caption(text: String, x: Float, y: Float, tint: Int, size: Float): (Canvas) -> Unit {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size.coerceIn(15*d, 32*d)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            color = tint
        }
        val pad = 9*d
        val wrap = ceil(Layout.getDesiredWidth(text, paint)).toInt().coerceIn(1, (width - 4*pad).toInt())
        val lines = StaticLayout.Builder.obtain(text, 0, text.length, paint, wrap)
            .setIncludePad(false).setMaxLines(8).setEllipsize(TextUtils.TruncateAt.END).build()
        val left = x.coerceIn(2*pad, width - wrap - 2*pad)
        val top = y.coerceAtMost(height - lines.height - 2*pad).coerceAtLeast(safeTop + pad)
        val backing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (Color.luminance(tint) > .25f) 0xf5111420.toInt() else 0xfaffffff.toInt()
        }
        return { canvas ->
            canvas.save()
            canvas.translate(left, top)
            canvas.drawRoundRect(-pad, -pad, wrap+pad, lines.height+pad, pad, pad, backing)
            lines.draw(canvas)
            canvas.restore()
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.clipRect(0f, safeTop, width.toFloat(), height.toFloat())
        for (mark in marks) mark(canvas)
    }
}
