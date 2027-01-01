package com.example.combinedsimulations.chain

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.MotionEvent
import com.example.combinedsimulations.ui.StatsOverlay
import com.example.combinedsimulations.ui.TouchHint
import kotlin.math.min

class ChainSimulationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var simulation: ChainSimulation? = null

    private val whitePaint = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL; isAntiAlias = true }
    private val obstaclePaint = Paint().apply { color = Color.GREEN; style = Paint.Style.FILL; isAntiAlias = true }
    private val initialComPaint = Paint().apply { color = Color.YELLOW; style = Paint.Style.FILL; isAntiAlias = true }
    private val comPaint = Paint().apply { color = Color.RED; style = Paint.Style.FILL; isAntiAlias = true }
    private val backgroundPaint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
    private val stats = StatsOverlay(context)
    private val touchHint = TouchHint(this)

    private var scaleX = 1f
    private var scaleY = 1f
    private var offsetX = 0f
    private var offsetY = 0f

    fun setSimulation(sim: ChainSimulation) {
        simulation = sim
    }

    fun addObstacleAtScreenPosition(screenX: Float, screenY: Float) {
        simulation?.let { sim ->
            val simX = (screenX - offsetX) / scaleX
            val simY = (screenY - offsetY) / scaleY
            sim.addObstacle(simX, simY)
        }
    }

    /** Called by the Activity when Setup is pressed: show the "tap here" hint. */
    fun showTouchHint() {
        touchHint.show()
    }

    /** Any touch on the canvas removes the "tap here" hint. Runs before the Activity's
     *  own touch listener and does not interfere with it. */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) touchHint.dismiss()
        return super.dispatchTouchEvent(event)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        simulation?.let { sim ->
            // See HoneycombSimulationView for the full explanation: deriving scale from
            // width alone assumes this view's height can accommodate worldHeight at
            // that scale, but the view has a fixed small height (260dp) while its width
            // spans the device -- content overflows vertically and gets silently
            // clipped, which reads as horizontal stretching even though nothing was
            // actually stretched.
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

        // Large yellow circle: initial center of mass, fixed at setup time.
        val initX = sim.initialCenterOfMassX * scaleX + offsetX
        val initY = sim.initialCenterOfMassY * scaleY + offsetY
        canvas.drawCircle(initX, initY, 14f, initialComPaint)

        for (obstacle in sim.getObstacles()) {
            val x = obstacle.x * scaleX + offsetX
            val y = obstacle.y * scaleY + offsetY
            val radius = sim.params.obstacleForce * scaleX
            canvas.drawCircle(x, y, radius, obstaclePaint)
        }

        for (particle in sim.getParticles()) {
            val x = particle.x * scaleX + offsetX
            val y = particle.y * scaleY + offsetY
            canvas.drawCircle(x, y, 3f, whitePaint)
        }

        // Small red dot: the current center of mass. This model deliberately breaks
        // Newton's third law, so the dot drifts away from the large yellow circle
        // (the starting center of mass); the Info tab explains why. Drawn last so it
        // is not hidden under the particles.
        if (sim.getParticles().isNotEmpty()) {
            val comX = sim.centerOfMassX * scaleX + offsetX
            val comY = sim.centerOfMassY * scaleY + offsetY
            canvas.drawCircle(comX, comY, 6f, comPaint)
        }

        stats.draw(
            canvas, width, height,
            "Particles: " + sim.getParticles().size,
            "Obstacles: " + sim.getObstacles().size,
            String.format("Max Distance: %.1f", sim.maxDistance)
        )
        touchHint.draw(canvas, "Tap near the particles to place obstacles")
    }
}
