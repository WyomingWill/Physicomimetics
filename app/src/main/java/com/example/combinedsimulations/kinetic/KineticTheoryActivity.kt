package com.example.combinedsimulations.kinetic

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.slider.Slider
import com.google.android.material.tabs.TabLayout
import com.example.combinedsimulations.R
import com.example.combinedsimulations.ui.ButtonRows
import com.example.combinedsimulations.ui.SimTabs
import kotlinx.coroutines.*

class KineticTheoryActivity : AppCompatActivity() {
    private lateinit var simulationView: KineticSimulationView
    private lateinit var histogramView: VelocityHistogramView
    private lateinit var simulation: KineticTheorySimulation
    private var simulationJob: Job? = null

    private var ticksPerUpdate = 1

    // Shown on the "How To" tab. One short paragraph per sentence so it can be skimmed.
    private val howToText = """
        Tap Setup Agents, then Move Agents.

        Wall Velocity controls how fast the two walls move; Temperature controls how much random kinetic energy is present.

        Speed runs several simulation steps per screen update, so everything happens faster; it does not change the physics.

        The histogram shows the velocity profile across the corridor.
    """.trimIndent()

    // Shown on the "Info" tab: what the model is and how it works.
    private val infoText = """
        WHAT IS IT?

        A model of a physics phenomenon called Couette flow, using kinetic theory rather than forces: particles carry only kinetic energy, and their velocities change through collisions with neighbors and "kicks" from two moving walls, rather than through attraction or repulsion.

        HOW IT WORKS

        When two particles get close, they undergo a randomized collision that conserves total momentum and speed. Two walls (drawn as red and yellow zones) inject velocity in opposite directions, driving a sweeping flow through the corridor - similar to fluid trapped between two surfaces sliding past each other.
    """.trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kinetic_theory)
        ButtonRows.fitAll(findViewById(android.R.id.content))

        simulationView = findViewById(R.id.simulationView)
        histogramView = findViewById(R.id.histogramView)
        simulation = KineticTheorySimulation()
        simulationView.setSimulation(simulation)
        histogramView.setSimulation(simulation)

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
            val numParticles = findViewById<Slider>(R.id.sliderParticles).value.toInt()
            simulation.setup(numParticles)
            simulationView.invalidate()
            histogramView.invalidate()
        }

        findViewById<View>(R.id.btnStart).setOnClickListener {
            if (simulationJob?.isActive != true) startSimulation()
        }

        findViewById<View>(R.id.btnStop).setOnClickListener { stopSimulation() }

        findViewById<View>(R.id.btnResample).setOnClickListener {
            simulation.resample()
            histogramView.invalidate()
        }

        findViewById<Slider>(R.id.sliderParticles).addOnChangeListener { _, value, _ ->
            findViewById<android.widget.TextView>(R.id.labelParticles).text =
                "Number of Particles: " + value.toInt()
        }

        findViewById<Slider>(R.id.sliderWallVelocity).addOnChangeListener { _, value, _ ->
            simulation.wallVelocity = value
            findViewById<android.widget.TextView>(R.id.labelWallVelocity).text =
                String.format("Wall Velocity: %.1f", value)
        }

        findViewById<Slider>(R.id.sliderTemperature).addOnChangeListener { _, value, _ ->
            simulation.temperature = value
            findViewById<android.widget.TextView>(R.id.labelTemperature).text =
                String.format("Temperature: %.3f", value)
        }

        findViewById<Slider>(R.id.sliderTicksPerUpdate).addOnChangeListener { _, value, _ ->
            ticksPerUpdate = value.toInt()
            findViewById<android.widget.TextView>(R.id.labelTicksPerUpdate).text =
                "Speed: " + value.toInt() + "x"
        }
    }

    private fun startSimulation() {
        simulationJob = lifecycleScope.launch {
            while (isActive) {
                // Same pattern as the other simulations: several physics steps per
                // screen update, then a fixed short pause. Speed never alters a step.
                repeat(ticksPerUpdate) { simulation.update() }
                withContext(Dispatchers.Main) {
                    simulationView.invalidate()
                    histogramView.invalidate()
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
