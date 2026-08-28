package com.example.combinedsimulations.honeycomb

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class HoneycombSimulationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var simulation: HoneycombSimulation? = null

    private val classAPaint = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL; isAntiAlias = true }
    private val classBPaint = Paint().apply { color = Color.YELLOW; style = Paint.Style.FILL; isAntiAlias = true }
    private val edgePaint = Paint().apply { color = Color.rgb(0x4F, 0xA9, 0x7C); style = Paint.Style.STROKE; strokeWidth = 2f; isAntiAlias = true }
    private val backgroundPaint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
    private val textPaint = Paint().apply { color = Color.WHITE; textSize = 30f; isAntiAlias = true }

    private var scaleX = 1f
    private var scaleY = 1f
    private var offsetX = 0f
    private var offsetY = 0f

    fun setSimulation(sim: HoneycombSimulation) {
        simulation = sim
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        simulation?.let { sim ->
            // Deriving scale from width alone (the old code: scaleX = w / worldWidth,
            // scaleY = scaleX) assumes the view's actual height can accommodate
            // worldHeight at that same scale -- but this view has a fixed, small height
            // (260dp) while its width spans however wide the device is. On a wide
            // device the content ends up far taller than the view, and Android clips
            // drawing to the view's own bounds, so most of the vertical extent gets cut
            // off -- what's left reads as "stretched horizontally" even though nothing
            // was actually stretched (scaleX and scaleY were always equal). Deriving
            // scale from whichever dimension is more constraining fixes this: the full
            // content always fits, with blank margin on whichever axis has room to
            // spare, instead of overflowing and being silently clipped.
            scaleX = min(w / sim.worldWidth, h / sim.worldHeight)
            scaleY = scaleX
            offsetX = w / 2f
            offsetY = h / 2f
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        val sim = simulation ?: return

        for (edge in sim.edges) {
            val x1 = edge.x1 * scaleX + offsetX; val y1 = edge.y1 * scaleY + offsetY
            val x2 = edge.x2 * scaleX + offsetX; val y2 = edge.y2 * scaleY + offsetY
            canvas.drawLine(x1, y1, x2, y2, edgePaint)
        }

        // Radius in *world units* (matching the original's "set size 5" circle shape,
        // i.e. diameter 5 = radius 2.5), scaled to the current render scale, with a
        // small pixel floor so dots stay visible at very small scale. This was the
        // actual cause of particles looking like they were disrupting the honeycomb:
        // with a fixed pixel radius (unrelated to scale), the aspect-ratio fix's smaller
        // render scale left correctly-spaced particles visually overlapping, since their
        // fixed-size dots no longer shrank along with everything else.
        val dotRadius = (2.5f * scaleX).coerceAtLeast(1.5f)

        for (p in sim.getParticles()) {
            val x = p.x * scaleX + offsetX
            val y = p.y * scaleY + offsetY
            canvas.drawCircle(x, y, dotRadius, if (p.isClassA) classAPaint else classBPaint)
        }

        drawText(canvas, "Particles: " + sim.getParticles().size, 10f, 30f)
        drawText(canvas, String.format("G Phase Transition: %.2f", sim.getG()), 10f, 60f)
        drawText(canvas, "Honeycomb Edges: " + sim.edges.size, 10f, 90f)
    }

    private fun drawText(canvas: Canvas, text: String, x: Float, y: Float) {
        canvas.drawText(text, x, y, textPaint)
    }
}
