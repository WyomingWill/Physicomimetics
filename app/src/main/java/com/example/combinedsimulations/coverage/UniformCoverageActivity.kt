package com.example.combinedsimulations.coverage

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.slider.Slider
import com.google.android.material.tabs.TabLayout
import com.example.combinedsimulations.R
import com.example.combinedsimulations.ui.ButtonRows
import com.example.combinedsimulations.ui.SimTabs
import com.example.combinedsimulations.ui.SimulationPaneLayout
import kotlinx.coroutines.*

class UniformCoverageActivity : AppCompatActivity() {
    private lateinit var simulationView: CoverageSimulationView
    private lateinit var histogramView: HistogramView
    private lateinit var simulation: UniformCoverageSimulation
    private var simulationJob: Job? = null

    private var ticksPerUpdate = 1

    // Shown on the "How To" tab. One short paragraph per sentence so it can be skimmed.
    private val howToText = """
        Tap Setup Agents, then Move Agents.

        The histogram below shows how evenly each of the nine regions has been visited - the colored bars should approach the yellow dashed "ideal" line over time.

        Mean Free Path Length controls how far an agent travels before turning.

        Speed runs several simulation steps per screen update, so everything happens faster; it does not change the physics.
    """.trimIndent()

    // Shown on the "Info" tab: what the model is and how it works.
    private val infoText = """
        WHAT IS IT?

        A group of agents tries to explore a square region as evenly as possible, combining a simple wander-and-avoid behavior with a physics-inspired idea borrowed from gas molecules: the mean free path, the average distance a particle travels before it collides with something.

        HOW IT WORKS

        Each agent moves forward until it senses a wall, another agent nearby, or has traveled its Mean Free Path Length, at which point it turns to a new random heading. Limiting how far an agent travels before turning, rather than letting it cross the whole region, produces much more even coverage of all nine regions of the square.
    """.trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_uniform_coverage)
        ButtonRows.fitAll(findViewById(android.R.id.content))
        // Shape of the canvas area for the landscape layout: the square arena has a histogram under it, so the pair is taller than wide.
        findViewById<SimulationPaneLayout>(R.id.interfaceContainer).worldAspect = 0.75f

        simulationView = findViewById(R.id.simulationView)
        histogramView = findViewById(R.id.histogramView)
        simulation = UniformCoverageSimulation()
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
            if (simulationJob?.isActive != true) {
                startSimulation()
            }
        }

        findViewById<View>(R.id.btnStop).setOnClickListener {
            stopSimulation()
        }

        findViewById<Slider>(R.id.sliderParticles).addOnChangeListener { _, value, _ ->
            findViewById<android.widget.TextView>(R.id.labelParticles).text =
                "Number of Particles: " + value.toInt()
        }

        findViewById<Slider>(R.id.sliderMeanFreePath).addOnChangeListener { _, value, _ ->
            simulation.meanFreePathLength = value.toInt()
            findViewById<android.widget.TextView>(R.id.labelMeanFreePath).text =
                "Mean Free Path Length: " + value.toInt()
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
