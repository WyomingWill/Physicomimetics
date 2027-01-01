package com.example.combinedsimulations.perfect

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.example.combinedsimulations.ui.StatsOverlay
import com.example.combinedsimulations.ui.onOff
import kotlin.math.min

class SimulationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var simulation: ParticleSimulation? = null

    private val whitePaint = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL; isAntiAlias = true }
    private val yellowPaint = Paint().apply { color = Color.YELLOW; style = Paint.Style.FILL; isAntiAlias = true }
    private val trailPaint = Paint().apply { color = Color.RED; style = Paint.Style.FILL; isAntiAlias = true }
    private val backgroundPaint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
    private val stats = StatsOverlay(context)

    private var scaleX = 1f
    private var scaleY = 1f
    private var offsetX = 0f
    private var offsetY = 0f

    fun setSimulation(sim: ParticleSimulation) {
        simulation = sim
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        simulation?.let { sim ->
            // See HoneycombSimulationView (in the honeycomb module) for the full
            // explanation: deriving scale from width alone assumes this view's height
            // can accommodate the same world extent at that scale, but the view has a
            // fixed small height (260dp) while its width spans the device -- content
            // overflows vertically and gets silently clipped, which reads as horizontal
            // stretching even though nothing was actually stretched.
            scaleX = min(w, h) / sim.getWorldSize()
            scaleY = scaleX
            offsetX = w / 2f
            offsetY = h / 2f
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)

        val sim = simulation ?: return

        // Red trail of the center of mass: the core visualization of this model. If
        // linear momentum is conserved the trail stays a single spot; when it is not,
        // the trail shows the drift. Drawn first so the particles stay on top. The
        // Clear button empties it (ParticleSimulation.clearTrail).
        for ((tx, ty) in sim.comTrail) {
            canvas.drawCircle(tx * scaleX + offsetX, -ty * scaleY + offsetY, 3f, trailPaint)
        }

        for (particle in sim.getParticles()) {
            val x = particle.x * scaleX + offsetX
            val y = -particle.y * scaleY + offsetY
            val paint = if (particle.color == 0) whitePaint else yellowPaint
            canvas.drawCircle(x, y, 2f, paint)
        }

        stats.draw(
            canvas, width, height,
            "Particles: " + sim.getParticles().size,
            "Square: " + onOff(sim.isSquareFormation)
        )
    }
}
