package com.example.combinedsimulations.ui

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import android.widget.LinearLayout
import kotlin.math.roundToInt

/**
 * The container that holds a simulation canvas (first child) and its scrolling controls
 * (last child). It replaces a plain vertical LinearLayout whose canvas had a fixed
 * height of 260dp, which left the swarm in a narrow band with black margins on wide
 * screens.
 *
 * It sizes the canvas from the shape of the simulated world (worldAspect = world width
 * divided by world height, set by the Activity) and from the space really available:
 *
 *  - Tall space (phone or tablet held upright): canvas on top, controls below.
 *    If the layout XML gives the canvas a layout_weight, that split is kept exactly as
 *    written. Otherwise the canvas is made just tall enough to show the whole world at
 *    full width, but never more than half the height so the controls stay reachable.
 *  - Wide space (landscape): canvas on the left at full height, controls on the right.
 *
 * The "canvas" child may itself be a group, for example a vertical LinearLayout holding
 * a simulation view with a histogram under it.
 *
 * Only the on-screen size of the canvas changes. The simulated world, and so the
 * physics, is exactly the same as before.
 *
 * Because it measures the real space on every layout pass, one layout file serves
 * phones, tablets, both orientations and split-screen windows; there are no separate
 * layout-land or layout-sw600dp copies to keep in step.
 */
class SimulationPaneLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    /** World width divided by world height. 1 means a square world. */
    var worldAspect: Float = 1f
        set(value) {
            if (value > 0f && value != field) {
                field = value
                requestLayout()
            }
        }

    init {
        isBaselineAligned = false
    }

    // The two children's sizes as written in the layout XML, remembered the first time
    // through so the upright arrangement can be restored after a spell side by side.
    private var remembered = false
    private var xmlCanvasWidth = 0
    private var xmlCanvasHeight = 0
    private var xmlCanvasWeight = 0f
    private var xmlControlsWidth = 0
    private var xmlControlsHeight = 0
    private var xmlControlsWeight = 0f

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)
            .roundToInt()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        if (childCount >= 2 && w > 0 && h > 0) arrange(w, h)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun arrange(w: Int, h: Int) {
        val canvasParams = getChildAt(0).layoutParams as LayoutParams
        val controlsParams = getChildAt(childCount - 1).layoutParams as LayoutParams

        if (!remembered) {
            xmlCanvasWidth = canvasParams.width
            xmlCanvasHeight = canvasParams.height
            xmlCanvasWeight = canvasParams.weight
            xmlControlsWidth = controlsParams.width
            xmlControlsHeight = controlsParams.height
            xmlControlsWeight = controlsParams.weight
            remembered = true
        }

        val sideBySide = w >= dp(SIDE_BY_SIDE_MIN_WIDTH_DP) && w >= h * 1.2f

        if (sideBySide) {
            if (orientation != HORIZONTAL) orientation = HORIZONTAL
            // Wide enough to show the whole world at full height, but always leaving
            // the controls a usable column.
            val controlsMin = maxOf(dp(CONTROLS_MIN_WIDTH_DP), (w * 0.4f).roundToInt())
            val wanted = (h * worldAspect).roundToInt()
            val canvasWidth = minOf(wanted, w - controlsMin).coerceAtLeast(w / 3)
            canvasParams.width = canvasWidth
            canvasParams.height = LayoutParams.MATCH_PARENT
            canvasParams.weight = 0f
            controlsParams.width = 0
            controlsParams.height = LayoutParams.MATCH_PARENT
            controlsParams.weight = 1f
        } else if (xmlCanvasWeight > 0f) {
            // The layout XML shares the height out by weight: keep it as written.
            if (orientation != VERTICAL) orientation = VERTICAL
            canvasParams.width = xmlCanvasWidth
            canvasParams.height = xmlCanvasHeight
            canvasParams.weight = xmlCanvasWeight
            controlsParams.width = xmlControlsWidth
            controlsParams.height = xmlControlsHeight
            controlsParams.weight = xmlControlsWeight
        } else {
            if (orientation != VERTICAL) orientation = VERTICAL
            // Tall enough to show the whole world at full width, within limits.
            val wanted = (w / worldAspect).roundToInt()
            val canvasHeight = maxOf(wanted, dp(CANVAS_MIN_HEIGHT_DP)).coerceAtMost(h / 2)
            canvasParams.width = LayoutParams.MATCH_PARENT
            canvasParams.height = canvasHeight
            canvasParams.weight = 0f
            controlsParams.width = LayoutParams.MATCH_PARENT
            controlsParams.height = 0
            controlsParams.weight = 1f
        }
    }

    private companion object {
        const val SIDE_BY_SIDE_MIN_WIDTH_DP = 560f
        const val CONTROLS_MIN_WIDTH_DP = 320f
        const val CANVAS_MIN_HEIGHT_DP = 200f
    }
}
