package com.example.combinedsimulations.chain

import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.combinedsimulations.R
import com.example.combinedsimulations.ui.ButtonRows
import com.google.android.material.slider.Slider
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.*

class ChainFormationActivity : AppCompatActivity() {
    private lateinit var simulationView: ChainSimulationView
    private lateinit var simulation: ChainSimulation
    private var simulationJob: Job? = null
    private var ticksPerUpdate = 1

    // Condensed from formation_chain.nlogo's own Info tab (William M. Spears and
    // Diana F. Spears, 2011), not written from scratch.
    private val infoText = """
        WHAT IS IT?

        An extension of Split Newtonian Formations. Multiple particles use F = ma and an elliptical "split Newtonian" force law to self-organize into chain formations instead of a 2D lattice.

        HOW IT WORKS

        Earlier force laws are "circularly symmetric" -- the same strength regardless of direction. Chains emerge from one simple change: making the force law elliptical instead of circular, with the ellipse's major axis aligned to each particle's own heading. Particles attract freely along their direction of travel but repel strongly to the sides, so instead of spreading into a grid they string out single-file.

        This deliberately breaks Newton's third law -- the force is no longer symmetric, so particles don't necessarily experience equal and opposite forces. Linear momentum is therefore not conserved, and the center of mass will drift over time (shown as a small red dot moving away from the large yellow circle, which marks the initial center of mass). That's expected, not a bug: it suffices for some particles to stay near the original cluster, which matters if this chain represents, say, a communication relay whose anchor point needs to stay findable.

        HOW TO USE IT

        Tap Setup, then Start. Touch the screen to place obstacles (shown as green disks); Obstacle Size controls their size. One is Born adds a particle near an existing one; Kill One removes a random particle (never the last). Major Axis and Minor Axis shape the ellipse -- try changing Minor Axis while a chain is forming to see how the width of the force law affects the result. Max Distance (shown on screen) tracks the largest gap ever seen between any two particles, a rough gauge of how straight or curved the chain has become. Ticks per Update lets you run several simulation steps per screen update, since it can be slow at high particle counts.
    """.trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chain_formation)
        ButtonRows.fitAll(findViewById(android.R.id.content))

        simulationView = findViewById(R.id.simulationView)
        simulation = ChainSimulation()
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
            simulation.clearObstacles()
            simulationView.invalidate()
        }

        findViewById<View>(R.id.btnAddParticle).setOnClickListener {
            simulation.addParticle()
            simulationView.invalidate()
        }

        findViewById<View>(R.id.btnRemoveParticle).setOnClickListener {
            simulation.removeParticle()
            simulationView.invalidate()
        }

        findViewById<Slider>(R.id.sliderParticles).addOnChangeListener { _, value, _ ->
            findViewById<android.widget.TextView>(R.id.labelParticles).text =
                "Number of Particles: " + value.toInt()
        }

        findViewById<Slider>(R.id.sliderMajorAxis).addOnChangeListener { _, value, _ ->
            simulation.params.majorAxis = value
            findViewById<android.widget.TextView>(R.id.labelMajorAxis).text =
                "Major Axis: " + value.toInt()
        }

        findViewById<Slider>(R.id.sliderMinorAxis).addOnChangeListener { _, value, _ ->
            simulation.params.minorAxis = value
            findViewById<android.widget.TextView>(R.id.labelMinorAxis).text =
                String.format("Minor Axis: %.1f", value)
        }

        findViewById<Slider>(R.id.sliderPower).addOnChangeListener { _, value, _ ->
            simulation.params.power = value
            findViewById<android.widget.TextView>(R.id.labelPower).text =
                String.format("Power: %.1f", value)
        }

        findViewById<Slider>(R.id.sliderForceMax).addOnChangeListener { _, value, _ ->
            simulation.params.forceMaximum = value
            findViewById<android.widget.TextView>(R.id.labelForceMax).text =
                String.format("Force Maximum: %.2f", value)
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

        findViewById<Slider>(R.id.sliderObstacleForce).addOnChangeListener { _, value, _ ->
            simulation.params.obstacleForce = value
            findViewById<android.widget.TextView>(R.id.labelObstacleForce).text =
                "Obstacle Size: " + value.toInt()
        }

        findViewById<Slider>(R.id.sliderTicksPerUpdate).addOnChangeListener { _, value, _ ->
            ticksPerUpdate = value.toInt()
            findViewById<android.widget.TextView>(R.id.labelTicksPerUpdate).text =
                "Ticks per Update: " + value.toInt()
        }

        simulationView.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                simulationView.addObstacleAtScreenPosition(event.x, event.y)
                v.invalidate()
                true
            } else false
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
