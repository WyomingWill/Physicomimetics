package com.example.combinedsimulations.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.TypedValue

/**
 * The one shared way of drawing the statistics text on a simulation canvas.
 *
 * Every SimulationView used to set its own text size in raw pixels (22 to 30), so the
 * text was small on a high-density phone and huge on a low-density tablet, where it
 * covered the swarm. This helper sizes the text in sp (so it follows the screen density
 * and the user's font-size setting) and draws all items as one or more horizontal lines
 * on a translucent band along the bottom edge of the canvas, out of the way of the
 * action. Items are separated by a middle dot and wrap onto extra lines as needed.
 *
 * Usage, at the end of a view's onDraw:
 *     stats.draw(canvas, width, height, "Particles: 50", "Goal: " + onOff(goalOn))
 */
class StatsOverlay(context: Context) {

    private val metrics = context.resources.displayMetrics

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = textSizePx(context)
        isAntiAlias = true
    }
    private val bandPaint = Paint().apply {
        color = Color.argb(150, 0, 0, 0)
        style = Paint.Style.FILL
    }
    private val padH = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 8f, metrics)
    private val padV = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 3f, metrics)
    private val lines = ArrayList<String>()

    fun draw(canvas: Canvas, viewWidth: Int, viewHeight: Int, vararg items: String) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val maxWidth = viewWidth - 2 * padH
        layoutLines(items, maxWidth)
        if (lines.isEmpty()) return

        val fm = textPaint.fontMetrics
        val lineHeight = fm.descent - fm.ascent
        val bandTop = viewHeight - (lines.size * lineHeight + 2 * padV)
        canvas.drawRect(0f, bandTop, viewWidth.toFloat(), viewHeight.toFloat(), bandPaint)
        for (i in lines.indices) {
            val baseline = bandTop + padV - fm.ascent + i * lineHeight
            canvas.drawText(lines[i], padH, baseline, textPaint)
        }
    }

    /** Greedy wrap: whole items per line; an item too wide for a line breaks at spaces. */
    private fun layoutLines(items: Array<out String>, maxWidth: Float) {
        lines.clear()
        var line = ""
        for (item in items) {
            if (item.isEmpty()) continue
            val candidate = if (line.isEmpty()) item else line + SEPARATOR + item
            if (textPaint.measureText(candidate) <= maxWidth) {
                line = candidate
                continue
            }
            if (line.isNotEmpty()) lines.add(line)
            line = ""
            if (textPaint.measureText(item) <= maxWidth) {
                line = item
            } else {
                for (word in item.split(' ')) {
                    val next = if (line.isEmpty()) word else "$line $word"
                    if (line.isNotEmpty() && textPaint.measureText(next) > maxWidth) {
                        lines.add(line)
                        line = word
                    } else {
                        line = next
                    }
                }
            }
        }
        if (line.isNotEmpty()) lines.add(line)
    }

    companion object {
        private const val TEXT_SP = 12f
        private const val SEPARATOR = "  \u00B7  "

        /** The app-wide size, in pixels, for any text drawn directly on a canvas. */
        fun textSizePx(context: Context): Float =
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, TEXT_SP, context.resources.displayMetrics
            )
    }
}

/** "on" / "off" wording for yes/no values in the statistics line. */
fun onOff(value: Boolean): String = if (value) "on" else "off"
