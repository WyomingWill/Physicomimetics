package com.example.combinedsimulations.ui

import android.text.TextPaint
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CompoundButton
import android.widget.LinearLayout
import java.util.WeakHashMap

/**
 * Stops button labels from breaking in the middle of a word ("REMO/VE", "FORM/ATION").
 *
 * Android wraps a word mid-way when it is wider than its button. How wide a label is
 * depends on the device: screen width, the system font, and the user's font-size
 * setting, so no fixed text size in the layout XML is safe everywhere. Instead, once a
 * row of buttons has been laid out, this measures every label with the real font and,
 * only if a word does not fit, shrinks the text of that whole row by the same factor
 * (never below MIN_SP) so the row keeps a uniform look.
 *
 * Call ButtonRows.fitAll(rootView) once from an Activity's onCreate, after
 * setContentView. It finds every horizontal LinearLayout that contains only buttons.
 *
 * Two kinds of row are handled:
 *  - equal-width rows (buttons with layout_width="0dp" and a weight): every word of
 *    every label must fit inside its button; labels may still wrap between words.
 *  - proportional rows (buttons with layout_width="wrap_content" and a weight, used
 *    for the five-button rows): each button is as wide as its label plus an equal
 *    share of the spare space, so the labels fit when their total width fits the row.
 */
object ButtonRows {

    private const val MIN_SP = 9f
    private const val SAFETY = 0.96f

    private val originalSizes = WeakHashMap<Button, Float>()

    fun fitAll(root: View) {
        if (root !is ViewGroup) return
        if (isButtonRow(root)) {
            watch(root as LinearLayout)
            return
        }
        for (i in 0 until root.childCount) fitAll(root.getChildAt(i))
    }

    private fun isButtonRow(group: ViewGroup): Boolean {
        if (group !is LinearLayout || group.orientation != LinearLayout.HORIZONTAL) return false
        if (group.childCount < 2) return false
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            // Switches and checkboxes are also Button subclasses: not what we want.
            if (child !is Button || child is CompoundButton) return false
        }
        return true
    }

    private fun watch(row: LinearLayout) {
        row.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            // Only a change of the row's width needs a new fit. Changing the text size
            // below causes another layout pass with the same width, which is ignored
            // here, so this cannot loop.
            if (right - left != oldRight - oldLeft) row.post { fit(row) }
        }
        if (row.width > 0) row.post { fit(row) }
    }

    private fun fit(row: LinearLayout) {
        val count = row.childCount
        val inner = row.width - row.paddingLeft - row.paddingRight
        if (count == 0 || inner <= 0) return

        val paint = TextPaint()
        var proportional = true
        var totalMargins = 0
        var totalPadding = 0
        var totalLabelWidth = 0f
        var tightestRatio = Float.MAX_VALUE

        for (i in 0 until count) {
            val button = row.getChildAt(i) as Button
            val original = originalSizes.getOrPut(button) { button.textSize }
            val lp = button.layoutParams as ViewGroup.MarginLayoutParams
            if (lp.width != ViewGroup.LayoutParams.WRAP_CONTENT) proportional = false
            totalMargins += lp.leftMargin + lp.rightMargin

            val padding = button.compoundPaddingLeft + button.compoundPaddingRight
            totalPadding += padding

            // Measure the label as it is really drawn: same font and letter spacing,
            // and in capitals if the button style shows capitals.
            paint.set(button.paint)
            paint.textSize = original
            val shown = button.transformationMethod?.getTransformation(button.text, button)
                ?: button.text
            val label = shown.toString()
            totalLabelWidth += paint.measureText(label)

            var widestWord = 0f
            for (word in label.split(' ', '\n')) {
                val w = paint.measureText(word)
                if (w > widestWord) widestWord = w
            }
            val room = (button.width - padding).toFloat()
            if (widestWord > 0f && room > 0f) {
                val ratio = room / widestWord
                if (ratio < tightestRatio) tightestRatio = ratio
            }
        }

        val ratio = if (proportional) {
            if (totalLabelWidth <= 0f) return
            (inner - totalMargins - totalPadding) / totalLabelWidth
        } else {
            if (tightestRatio == Float.MAX_VALUE) return
            tightestRatio
        }
        val factor = if (ratio * SAFETY >= 1f) 1f else ratio * SAFETY

        val minPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, MIN_SP, row.resources.displayMetrics
        )
        for (i in 0 until count) {
            val button = row.getChildAt(i) as Button
            val original = originalSizes[button] ?: continue
            // Never enlarge beyond the size set in the layout; never go below MIN_SP
            // unless the layout itself already asked for something smaller.
            val target = maxOf(original * factor, minOf(minPx, original))
            if (kotlin.math.abs(button.textSize - target) > 0.5f) {
                button.setTextSize(TypedValue.COMPLEX_UNIT_PX, target)
            }
        }
    }
}
