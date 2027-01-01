package com.example.combinedsimulations.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.TypedValue
import android.view.View

/**
 * A short prompt drawn on top of a simulation canvas to tell the user that touching it
 * does something, for example "Tap here to place an obstacle". Testers did not discover
 * the touch features on their own.
 *
 * It is drawn inside the canvas as a rounded, see-through dark label with white text,
 * centred near the top (the statistics band is along the bottom). It takes no layout
 * space.
 *
 * How to use it:
 *  - the view calls hint.draw(canvas, "Tap to ...") at the end of onDraw;
 *  - nothing is drawn until hint.show() is called. The Activity calls it (through the
 *    view's showTouchHint()) when Setup is pressed, because that is the moment a tap
 *    becomes useful: Setup wipes anything placed before it;
 *  - the hint then stays for a few seconds and fades out, or disappears at once when
 *    hint.dismiss() is called on the user's first touch. Each Setup shows it again.
 */
class TouchHint(private val view: View) {

    private val metrics = view.resources.displayMetrics
    private fun dp(value: Float) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, metrics)

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, metrics)
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }
    private val pillPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val pill = RectF()
    private val lines = ArrayList<String>()

    private var firstShownAt = 0L
    private var dismissed = true

    /** Start showing the hint (again). */
    fun show() {
        dismissed = false
        firstShownAt = 0L
        view.invalidate()
    }

    /** Remove a timed hint immediately (call on the user's first touch). */
    fun dismiss() {
        if (!dismissed) {
            dismissed = true
            view.invalidate()
        }
    }

    fun draw(canvas: Canvas, text: String) {
        if (dismissed || text.isEmpty() || view.width <= 0) return

        var strength = 1f
        val now = SystemClock.uptimeMillis()
        if (firstShownAt == 0L) {
            firstShownAt = now
            // The canvas may not be redrawing (simulation not started), so ask for
            // one redraw when the visible time is up, to begin the fade.
            view.postInvalidateDelayed(VISIBLE_MS + 30)
        }
        val age = now - firstShownAt
        if (age >= VISIBLE_MS + FADE_MS) {
            dismissed = true
            return
        }
        if (age > VISIBLE_MS) {
            strength = 1f - (age - VISIBLE_MS).toFloat() / FADE_MS
            view.postInvalidateOnAnimation()
        }

        // A "\n" in the text starts a new line. Each of those parts is then wrapped
        // onto as many lines as the canvas width needs.
        val maxWidth = view.width - dp(40f)
        lines.clear()
        for (part in text.split('\n')) {
            var line = ""
            for (word in part.split(' ')) {
                val next = if (line.isEmpty()) word else "$line $word"
                if (line.isNotEmpty() && textPaint.measureText(next) > maxWidth) {
                    lines.add(line)
                    line = word
                } else {
                    line = next
                }
            }
            if (line.isNotEmpty()) lines.add(line)
        }

        var widest = 0f
        for (line in lines) {
            val w = textPaint.measureText(line)
            if (w > widest) widest = w
        }
        val fm = textPaint.fontMetrics
        val lineHeight = fm.descent - fm.ascent
        val padH = dp(14f)
        val padV = dp(8f)
        val centerX = view.width / 2f
        val top = dp(12f)
        pill.set(
            centerX - widest / 2 - padH, top,
            centerX + widest / 2 + padH, top + lines.size * lineHeight + 2 * padV
        )

        pillPaint.alpha = (170 * strength).toInt()
        textPaint.alpha = (255 * strength).toInt()
        val radius = dp(16f)
        canvas.drawRoundRect(pill, radius, radius, pillPaint)
        for (n in lines.indices) {
            canvas.drawText(lines[n], centerX, top + padV - fm.ascent + n * lineHeight, textPaint)
        }
    }

    private companion object {
        const val VISIBLE_MS = 8000L
        const val FADE_MS = 800L
    }
}
