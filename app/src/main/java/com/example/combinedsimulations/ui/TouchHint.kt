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
 * Two ways to use it, from the end of a view's onDraw:
 *  - hint.draw(canvas, "Tap here to ...")
 *      Shown for a few seconds from the first time it is drawn, then fades out. Call
 *      hint.dismiss() on the first touch to remove it at once.
 *  - hint.draw(canvas, text, stayUntilCleared = true)
 *      Shown for as long as the view keeps asking for it; pass "" when the prompt no
 *      longer applies. Used where the touch is a required step, not an optional extra.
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
    private var dismissed = false

    /** Remove a timed hint immediately (call on the user's first touch). */
    fun dismiss() {
        if (!dismissed) {
            dismissed = true
            view.invalidate()
        }
    }

    fun draw(canvas: Canvas, text: String, stayUntilCleared: Boolean = false) {
        if (text.isEmpty() || view.width <= 0) return

        var strength = 1f
        if (!stayUntilCleared) {
            if (dismissed) return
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
        }

        // Break the text onto two lines if it is wider than the canvas allows.
        val maxWidth = view.width - dp(40f)
        lines.clear()
        if (textPaint.measureText(text) <= maxWidth || !text.contains(' ')) {
            lines.add(text)
        } else {
            var best = -1
            var i = text.indexOf(' ')
            while (i >= 0) {
                if (best < 0 || kotlin.math.abs(i - text.length / 2) < kotlin.math.abs(best - text.length / 2)) best = i
                i = text.indexOf(' ', i + 1)
            }
            lines.add(text.substring(0, best))
            lines.add(text.substring(best + 1))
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
