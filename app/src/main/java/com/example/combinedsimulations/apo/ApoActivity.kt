package com.example.combinedsimulations.apo

import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.slider.Slider
import com.google.android.material.tabs.TabLayout
import com.example.combinedsimulations.R
import com.example.combinedsimulations.ui.ButtonRows
import com.example.combinedsimulations.ui.SimTabs
import kotlinx.coroutines.*

class ApoActivity : AppCompatActivity() {
    private lateinit var simulationView: ApoSimulationView
    private lateinit var simulation: ApoSimulation
    private var simulationJob: Job? = null
    private var ticksPerUpdate = 1

    // Shown on the "How To" tab. One short paragraph per sentence so it can be skimmed.
    private val howToText = """
        Tap Setup, then Move Robots.

        Touch anywhere on the landscape to move the optimum to that location.

        Noise controls how unreliable each fitness reading is. Raise it to see how well the swarm still finds the optimum.

        Zoom In reveals finer structure in the landscape (Reset Zoom returns to normal).

        Speed runs several simulation steps per screen update, so everything happens faster; it does not change the physics.

        Distance to Optimum, shown on screen, tracks how close the formation's center of mass currently is to the true optimum.
    """.trimIndent()

    // Shown on the "Info" tab: what the model is and how it works.
    private val infoText = """
        WHAT IS IT?

        Robots use the same self-organizing lattice force as the other formation models, but with an added twist: they are also searching for the minimum of a noisy mathematical function (the Rastrigan function), a classic hard optimization problem with many local dips that can trap a naive search.

        HOW IT WORKS

        Each pair of neighboring robots compares its own (noisy) fitness reading to its neighbor's. Whichever robot senses the better value pulls its neighbor toward it - an intentionally lopsided, not-equal-and-opposite force. The yellow-shaded landscape shows the function's value at every point; the blue dot marks the true optimum.
    """.trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_apo)
        ButtonRows.fitAll(findViewById(android.R.id.content))

        simulationView = findViewById(R.id.simulationView)
        simulation = ApoSimulation()
        simulationView.setSimulation(simulation)

        setupTabs()
        setupControls()
    }

    private fun setupTabs() {
        findViewById<android.widget.TextView>(R.id.howToText).text = howToText
        findViewById<android.widget.TextView>(R.id.infoText).text = infoText
        SimTabs.setup(
            findViewById<TabLayout>(R.id.tabLayout),
            findViewById<View>(R.id.interfaceContainer),
            findViewById<View>(R.id.howToContainer),
            findViewById<View>(R.id.infoContainer)
        )
    }

    private fun setupControls() {
        findViewById<View>(R.id.btnSetup).setOnClickListener {
            stopSimulation()
            val count = findViewById<Slider>(R.id.sliderRobots).value.toInt()
            simulation.setup(count)
            simulationView.showTouchHint()
            simulationView.invalidate()
        }

        findViewById<View>(R.id.btnStart).setOnClickListener {
            if (simulationJob?.isActive != true) startSimulation()
        }

        findViewById<View>(R.id.btnStop).setOnClickListener { stopSimulation() }

        findViewById<View>(R.id.btnClearPatches).setOnClickListener {
            simulation.clearPatches()
            simulationView.invalidate()
        }

        findViewById<View>(R.id.btnZoomIn).setOnClickListener {
            simulation.zoomIn()
            simulationView.invalidate()
        }

        findViewById<View>(R.id.btnResetZoom).setOnClickListener {
            simulation.resetZoom()
            simulationView.invalidate()
        }

        findViewById<Slider>(R.id.sliderRobots).addOnChangeListener { _, value, _ ->
            findViewById<android.widget.TextView>(R.id.labelRobots).text =
                "Number of Robots: " + value.toInt()
        }

        findViewById<Slider>(R.id.sliderForceMax).addOnChangeListener { _, value, _ ->
            simulation.forceMaximum = value
            findViewById<android.widget.TextView>(R.id.labelForceMax).text =
                String.format("Force Maximum: %.1f", value)
        }

        findViewById<Slider>(R.id.sliderFriction).addOnChangeListener { _, value, _ ->
            simulation.friction = value
            findViewById<android.widget.TextView>(R.id.labelFriction).text =
                String.format("Friction: %.2f", value)
        }

        findViewById<Slider>(R.id.sliderTimeStep).addOnChangeListener { _, value, _ ->
            simulation.timeStep = value
            findViewById<android.widget.TextView>(R.id.labelTimeStep).text =
                String.format("Time Step: %.2f", value)
        }

        findViewById<Slider>(R.id.sliderSeparation).addOnChangeListener { _, value, _ ->
            simulation.desiredSeparation = value
            findViewById<android.widget.TextView>(R.id.labelSeparation).text =
                "Desired Separation: " + value.toInt()
        }

        findViewById<Slider>(R.id.sliderNoise).addOnChangeListener { _, value, _ ->
            simulation.setNoise(value)
            findViewById<android.widget.TextView>(R.id.labelNoise).text =
                "Noise: " + value.toInt()
            simulationView.invalidate()
        }

        findViewById<Slider>(R.id.sliderTicksPerUpdate).addOnChangeListener { _, value, _ ->
            ticksPerUpdate = value.toInt()
            findViewById<android.widget.TextView>(R.id.labelTicksPerUpdate).text =
                "Speed: " + value.toInt() + "x"
        }

        simulationView.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                val (sx, sy) = simulationView.screenToSim(event.x, event.y)
                simulation.moveOptimum(sx, sy)
                v.invalidate()
                true
            } else false
        }
    }

    private fun startSimulation() {
        simulationJob = lifecycleScope.launch {
            while (isActive) {
                // Recording granularity stays at 1 screen pixel per dot (unchanged from
                // the original). The 10x-more-dots effect comes entirely from the larger
                // trail cap below (ApoSimulation.kt, comTrail.size > 5000) -- the trail
                // just remembers 10x more travel distance now, at the same dot density.
                simulation.trailMinDistance = 1f / simulationView.getScale()
                repeat(ticksPerUpdate) {
                    simulation.step()
                }
                withContext(Dispatchers.Main) {
                    simulationView.invalidate()
                }
                delay(16)
            }
        }
    }

    private fun stopSimulation() {
        simulationJob?.cancel()
        simulationJob = null
    }

    override fun onPause() {
        super.onPause()
        stopSimulation()
    }
}
