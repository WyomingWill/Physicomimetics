package com.example.combinedsimulations.honeycomb

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.combinedsimulations.R
import com.example.combinedsimulations.ui.ButtonRows
import com.google.android.material.slider.Slider
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.*

class HoneycombActivity : AppCompatActivity() {
    private lateinit var simulationView: HoneycombSimulationView
    private lateinit var simulation: HoneycombSimulation
    private var simulationJob: Job? = null
    private var ticksPerUpdate = 1

    // Condensed from honeycomb.nlogo's own Info tab (William M. Spears, 2011).
    private val infoText = """
        WHAT IS IT?

        A modification of Split Newtonian Formations. Multiple particles use F = ma and a split Newtonian force law to self-organize into a honeycomb lattice instead of a square one.

        HOW IT WORKS

        Particles split into two classes by id (shown as white and yellow). Same-class neighbors are made to perceive each other as closer than they really are, so they settle into a wide, loosely-packed triangular arrangement; different-class neighbors use the true distance, and it's exactly those cross-class pairs that form the honeycomb's actual edges. Two interleaved triangular lattices, offset correctly, is a honeycomb -- for a given separation distance, it covers more area than any other regular lattice.

        Each particle also continuously and independently oscillates between this honeycomb scaling and a square-lattice scaling. The square lattice is a stable but undesired arrangement (a "potential well"); this constant perturbation is what keeps particles from settling into it, so the larger, more useful honeycomb lattice ends up dominating.

        This model has been deliberately simplified (fixed force parameters, no momentum tracking) so it stays fast with up to 200 particles.

        HOW TO USE IT

        Tap Setup, then Start. Green edges get traced between properly-spaced honeycomb neighbors periodically once the lattice has had time to settle -- Clear erases them. Desired Separation controls the target spacing; try changing it while the simulation is running, both slowly and abruptly. Ticks per Update lets you run several simulation steps per screen update, since it can be slow at high particle counts.
    """.trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_honeycomb)
        ButtonRows.fitAll(findViewById(android.R.id.content))

        simulationView = findViewById(R.id.simulationView)
        simulation = HoneycombSimulation()
        simulationView.setSimulation(simulation)

        setupTabs()
        setupControls()
    }

    private fun setupTabs() {
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val interfaceContainer = findViewById<View>(R.id.interfaceContainer)
        val infoContainer = findViewById<View>(R.id.infoContainer)
        findViewById<android.widget.TextView>(R.id.infoText).text = infoText

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                if (tab.position == 0) {
                    interfaceContainer.visibility = View.VISIBLE
                    infoContainer.visibility = View.GONE
                } else {
                    interfaceContainer.visibility = View.GONE
                    infoContainer.visibility = View.VISIBLE
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun setupControls() {
        findViewById<View>(R.id.btnSetup).setOnClickListener {
            stopSimulation()
            val numParticles = findViewById<Slider>(R.id.sliderParticles).value.toInt()
            simulation.setup(numParticles)
            simulationView.invalidate()
        }

        findViewById<View>(R.id.btnStart).setOnClickListener {
            if (simulationJob?.isActive != true) startSimulation()
        }

        findViewById<View>(R.id.btnStop).setOnClickListener { stopSimulation() }

        findViewById<View>(R.id.btnClear).setOnClickListener {
            simulation.clearEdges()
            simulationView.invalidate()
        }

        findViewById<Slider>(R.id.sliderParticles).addOnChangeListener { _, value, _ ->
            findViewById<android.widget.TextView>(R.id.labelParticles).text =
                "Number of Particles: " + value.toInt()
        }

        findViewById<Slider>(R.id.sliderFriction).addOnChangeListener { _, value, _ ->
            simulation.params.friction = value
            findViewById<android.widget.TextView>(R.id.labelFriction).text =
                String.format("Friction: %.2f", value)
        }

        findViewById<Slider>(R.id.sliderTimeStep).addOnChangeListener { _, value, _ ->
            simulation.params.timeStep = value
            findViewById<android.widget.TextView>(R.id.labelTimeStep).text =
                String.format("Time Step: %.2f", value)
        }

        findViewById<Slider>(R.id.sliderSeparation).addOnChangeListener { _, value, _ ->
            simulation.params.desiredSeparation = value
            findViewById<android.widget.TextView>(R.id.labelSeparation).text =
                "Desired Separation: " + value.toInt()
        }

        findViewById<Slider>(R.id.sliderTicksPerUpdate).addOnChangeListener { _, value, _ ->
            ticksPerUpdate = value.toInt()
            findViewById<android.widget.TextView>(R.id.labelTicksPerUpdate).text =
                "Ticks per Update: " + value.toInt()
        }
    }

    private fun startSimulation() {
        simulationJob = lifecycleScope.launch {
            while (isActive) {
                repeat(ticksPerUpdate) { simulation.update() }
                withContext(Dispatchers.Main) { simulationView.invalidate() }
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
