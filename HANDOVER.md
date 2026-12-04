# Physicomimetics — Technical Handover

> **Update 2026-12-04:** this document predates the Google Play preparation. Since then:
> applicationId is `com.wyomingwill.physicomimetics`, compileSdk/targetSdk are 36, release
> signing is configured, root layouts use `fitsSystemWindows`, and the app is in closed
> testing review. See the "Google Play release status" section of `CLAUDE.md`, which takes
> precedence where the two differ.

Android app, `com.example.combinedsimulations`. Handover for a fresh chat session
(previous session hit memory/context lag after a long iterative development history).
A full project zip and a `CLAUDE.md` (project conventions + NetLogo-porting lessons) were
delivered separately in the prior session and should be attached alongside this document
— this handover captures the technical state; `CLAUDE.md` captures the *why* behind the
conventions and the debugging methodology that got this codebase to its current state.

---

## 1. Tech Stack

| | |
|---|---|
| Language | Kotlin (no Java source in the project) |
| UI framework | **XML Views**, not Jetpack Compose. Every screen is a hand-written `View` subclass drawing on a `Canvas` in `onDraw`, wired from an `AppCompatActivity` via `findViewById`. (A separate, unrelated standalone Compose prototype, `CPTSwarmSim`, exists from early in this project's history but is not part of this app.) |
| Architecture | No formal pattern (no MVVM/MVI, no ViewModel, no LiveData/Flow, no DI framework). Each module is a flat `Simulation` (physics/state, plain Kotlin) + `SimulationView` (rendering) + `Activity` (wiring, owns the run loop as a `lifecycleScope` coroutine) triad. This is a deliberate, consistent simplicity — see §3 for the pattern in full. |
| Gradle plugin (AGP) | 8.13.2 |
| Kotlin plugin | 2.1.0 |
| Gradle wrapper | 9.3.0 |
| `compileSdk` | 35 |
| `minSdk` | 24 |
| `targetSdk` | 35 |
| Java compatibility | 17 (`sourceCompatibility`/`targetCompatibility`/`jvmTarget`) |
| Concurrency | Kotlin coroutines (`kotlinx-coroutines-android:1.9.0`) — every simulation's run loop is a `lifecycleScope.launch { while (isActive) { ...; delay(16) } }` coroutine, not a `Handler`/`Timer`/Thread |
| Key dependencies | `androidx.core-ktx:1.15.0`, `androidx.appcompat:1.7.0`, `com.google.android.material:1.12.0` (sliders, `TabLayout`), `androidx.constraintlayout:2.2.0`, `androidx.lifecycle-runtime-ktx:2.8.7` |
| Build variants | Only `release` configured (`minifyEnabled false`); no separate `debug` block, no flavors |

### `app/build.gradle` (full)

```groovy
plugins {
    id 'com.android.application'
    id 'org.jetbrains.kotlin.android'
}

android {
    namespace 'com.example.combinedsimulations'
    compileSdk 35

    defaultConfig {
        applicationId "com.example.combinedsimulations"
        minSdk 24
        targetSdk 35
        versionCode 1
        versionName "1.0"
    }

    buildTypes {
        release {
            minifyEnabled false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = '17'
    }
}

dependencies {
    implementation 'androidx.core:core-ktx:1.15.0'
    implementation 'androidx.appcompat:appcompat:1.7.0'
    implementation 'com.google.android.material:material:1.12.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.2.0'
    implementation 'androidx.lifecycle:lifecycle-runtime-ktx:2.8.7'
    implementation 'org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0'
}

```

### Project-level `build.gradle` (full)

```groovy
plugins {
    id 'com.android.application' version '8.13.2' apply false
    id 'com.android.library' version '8.13.2' apply false
    id 'org.jetbrains.kotlin.android' version '2.1.0' apply false
}

```

### `settings.gradle` (full)

```groovy
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Physicomimetics"
include ':app'

```

---

## 2. Project Structure

```
Physicomimetics/
├── CLAUDE.md                                   # project conventions + NetLogo-porting lessons (delivered previously)
├── build.gradle                                # project-level: AGP 8.13.2, Kotlin 2.1.0
├── settings.gradle
├── gradle/wrapper/gradle-wrapper.properties    # Gradle 9.3.0
└── app/
    ├── build.gradle                            # compileSdk 35, minSdk 24, targetSdk 35, Java 17
    └── src/main/
        ├── AndroidManifest.xml                 # 10 activities registered, all NoActionBar via AppTheme
        ├── java/com/example/combinedsimulations/
        │   ├── MainMenuActivity.kt             # entry point, 10 buttons -> 10 Activities
        │   ├── apo/                            # Artificial Physics Optimization
        │   │   ├── ApoActivity.kt
        │   │   ├── ApoSimulation.kt
        │   │   └── ApoSimulationView.kt
        │   ├── chain/                          # Chain Formations (ported from formation_chain.nlogo)
        │   │   ├── ChainFormationActivity.kt
        │   │   ├── ChainSimulation.kt
        │   │   └── ChainSimulationView.kt
        │   ├── coverage/                       # Uniform Coverage
        │   │   ├── UniformCoverageActivity.kt
        │   │   ├── UniformCoverageSimulation.kt
        │   │   ├── CoverageSimulationView.kt
        │   │   └── HistogramView.kt
        │   ├── dinos/                          # Bioluminescence
        │   │   ├── DinosActivity.kt
        │   │   ├── DinosSimulation.kt
        │   │   └── DinosSimulationView.kt
        │   ├── fluxotaxis/                     # Chemical Plume Tracing (ported from a C/GTK research tool, NOT NetLogo)
        │   │   ├── FluxotaxisActivity.kt
        │   │   ├── FluxotaxisSimulation.kt
        │   │   ├── FluxotaxisSimulationView.kt
        │   │   └── sim/                        # physics engine, separated from the Android-facing wrapper above
        │   │       ├── Agent.kt
        │   │       ├── Fluxotaxis.kt           # SwarmController: agent algorithms (Fluxotaxis/Chemotaxis/Anemotaxis/Casting)
        │   │       ├── PlumeSimulator.kt        # Gaussian-puff plume + colored-noise wind field
        │   │       ├── Scenario.kt             # tunable constants, ported from Scenario.h
        │   │       ├── SimulationEngine.kt      # orchestrates map+plume+swarm
        │   │       └── WorldMap.kt
        │   ├── honeycomb/                      # Honeycomb Formations (ported from honeycomb.nlogo) -- REFERENCE MODULE, see below
        │   │   ├── HoneycombActivity.kt
        │   │   ├── HoneycombSimulation.kt
        │   │   └── HoneycombSimulationView.kt
        │   ├── kinetic/                         # Kinetic Theory (Couette Flow)
        │   │   ├── KineticTheoryActivity.kt
        │   │   ├── KineticTheorySimulation.kt
        │   │   ├── KineticSimulationView.kt
        │   │   └── VelocityHistogramView.kt
        │   ├── newtonian/                       # Split Newtonian Formations
        │   │   ├── NewtonianFormationActivity.kt
        │   │   ├── ParticleSimulation.kt
        │   │   └── SimulationView.kt
        │   ├── particle/                        # Lennard-Jones Formations
        │   │   ├── ParticleFormationActivity.kt
        │   │   ├── ParticleSimulation.kt
        │   │   └── SimulationView.kt
        │   └── perfect/                         # Perfect Lattice Formations
        │       ├── PerfectFormationActivity.kt
        │       ├── ParticleSimulation.kt
        │       └── SimulationView.kt
        └── res/
            ├── layout/
            │   ├── activity_main_menu.xml
            │   ├── activity_apo.xml
            │   ├── activity_chain_formation.xml
            │   ├── activity_uniform_coverage.xml
            │   ├── activity_dinos.xml
            │   ├── activity_fluxotaxis.xml
            │   ├── activity_honeycomb.xml
            │   ├── activity_kinetic_theory.xml
            │   ├── activity_newtonian_formation.xml
            │   ├── activity_particle_formation.xml
            │   ├── activity_perfect_formation.xml
            │   ├── fluxo_spinner_item.xml           # Fluxotaxis-specific spinner styling
            │   └── fluxo_spinner_dropdown_item.xml
            ├── values/
            │   ├── themes.xml                       # AppTheme (NoActionBar base) -- applies teal/cyan styling app-wide
            │   ├── colors.xml
            │   └── styles.xml
            ├── color/
            │   ├── fluxo_switch_thumb.xml
            │   └── fluxo_switch_track.xml
            └── drawable/
                ├── fluxo_dropdown_arrow.xml
                ├── fluxo_spinner_background.xml
                └── ic_launcher.xml
```

**Note on package-name collisions:** `newtonian/`, `particle/`, and `perfect/` each contain
a file literally named `SimulationView.kt` and (for `newtonian`/`perfect`) `ParticleSimulation.kt`
— these are distinct files in distinct packages, not duplicates. If pulling files out of
their package folders (e.g. for individual-file delivery instead of a zip), they must be
renamed to avoid collisions — this has come up before.

---

## 3. Current Implementation

### 3a. The module pattern (read this first)

Every one of the 10 modules — pre-existing or newly ported — follows the same triad,
demonstrated here in full with **Honeycomb Formations**, the most recently and thoroughly
debugged module and the one that best reflects every app-wide convention:

- **`<Name>Simulation.kt`** — plain Kotlin, holds all physics/state. A `data class Params`
  for slider-controlled tunables, a particle/agent class, and the simulation class itself
  with `setup()`, `update()`, and getters. No Android imports.
- **`<Name>SimulationView.kt`** — `View` subclass. `onSizeChanged` computes a screen scale
  from the simulation's world coordinates; `onDraw` clears to black and draws the current
  state. Holds a nullable reference to the `Simulation`, set via `setSimulation()`.
- **`<Name>Activity.kt`** — `AppCompatActivity`. `onCreate` inflates the layout, creates
  the `Simulation`, wires every slider/button, and owns a `lifecycleScope` coroutine that
  drives the run loop (`repeat(ticksPerUpdate) { simulation.update() }` → `invalidate()` →
  `delay(16)`).
- **`activity_<name>.xml`** — a `TabLayout` (first tab = the simulation's own display
  name, second tab = "Info"), the `SimulationView`, and a scrollable column of sliders/
  buttons below it.

### 3b. Shared/entry-point files (full)

#### `MainMenuActivity.kt`

```kotlin
package com.example.combinedsimulations

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.combinedsimulations.particle.ParticleFormationActivity
import com.example.combinedsimulations.coverage.UniformCoverageActivity
import com.example.combinedsimulations.newtonian.NewtonianFormationActivity
import com.example.combinedsimulations.kinetic.KineticTheoryActivity
import com.example.combinedsimulations.dinos.DinosActivity
import com.example.combinedsimulations.apo.ApoActivity
import com.example.combinedsimulations.perfect.PerfectFormationActivity
import com.example.combinedsimulations.fluxotaxis.FluxotaxisActivity
import com.example.combinedsimulations.chain.ChainFormationActivity
import com.example.combinedsimulations.honeycomb.HoneycombActivity

class MainMenuActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_menu)

        findViewById<android.view.View>(R.id.btnParticleFormation).setOnClickListener {
            startActivity(Intent(this, ParticleFormationActivity::class.java))
        }

        findViewById<android.view.View>(R.id.btnUniformCoverage).setOnClickListener {
            startActivity(Intent(this, UniformCoverageActivity::class.java))
        }

        findViewById<android.view.View>(R.id.btnNewtonianFormation).setOnClickListener {
            startActivity(Intent(this, NewtonianFormationActivity::class.java))
        }

        findViewById<android.view.View>(R.id.btnKineticTheory).setOnClickListener {
            startActivity(Intent(this, KineticTheoryActivity::class.java))
        }

        findViewById<android.view.View>(R.id.btnDinos).setOnClickListener {
            startActivity(Intent(this, DinosActivity::class.java))
        }

        findViewById<android.view.View>(R.id.btnApo).setOnClickListener {
            startActivity(Intent(this, ApoActivity::class.java))
        }

        findViewById<android.view.View>(R.id.btnPerfectFormation).setOnClickListener {
            startActivity(Intent(this, PerfectFormationActivity::class.java))
        }

        findViewById<android.view.View>(R.id.btnFluxotaxis).setOnClickListener {
            startActivity(Intent(this, FluxotaxisActivity::class.java))
        }

        findViewById<android.view.View>(R.id.btnChainFormation).setOnClickListener {
            startActivity(Intent(this, ChainFormationActivity::class.java))
        }

        findViewById<android.view.View>(R.id.btnHoneycomb).setOnClickListener {
            startActivity(Intent(this, HoneycombActivity::class.java))
        }
    }
}

```

#### `AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <application
        android:allowBackup="true"
        android:icon="@drawable/ic_launcher"
        android:label="Physicomimetics"
        android:roundIcon="@drawable/ic_launcher"
        android:supportsRtl="true"
        android:theme="@style/AppTheme">

        <activity
            android:name=".MainMenuActivity"
            android:exported="true"
            android:screenOrientation="sensorPortrait">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <activity
            android:name=".particle.ParticleFormationActivity"
            android:label="Lennard-Jones Formations"
            android:exported="false"
            android:screenOrientation="fullSensor" />

        <activity
            android:name=".newtonian.NewtonianFormationActivity"
            android:label="Split Newtonian Formations"
            android:exported="false"
            android:screenOrientation="fullSensor" />

        <activity
            android:name=".coverage.UniformCoverageActivity"
            android:label="Uniform Coverage"
            android:exported="false"
            android:screenOrientation="fullSensor" />

        <activity
            android:name=".kinetic.KineticTheoryActivity"
            android:label="Kinetic Theory (Couette Flow)"
            android:exported="false"
            android:screenOrientation="fullSensor" />

        <activity
            android:name=".dinos.DinosActivity"
            android:label="Bioluminescence"
            android:exported="false"
            android:screenOrientation="fullSensor" />

        <activity
            android:name=".apo.ApoActivity"
            android:label="Artificial Physics Optimization"
            android:exported="false"
            android:screenOrientation="fullSensor" />

        <activity
            android:name=".perfect.PerfectFormationActivity"
            android:label="Perfect Lattice Formations"
            android:exported="false"
            android:screenOrientation="fullSensor" />

        <activity
            android:name=".fluxotaxis.FluxotaxisActivity"
            android:label="Chemical Plume Tracing"
            android:exported="false"
            android:screenOrientation="fullSensor" />

        <activity
            android:name=".chain.ChainFormationActivity"
            android:label="Chain Formations"
            android:exported="false"
            android:screenOrientation="fullSensor" />

        <activity
            android:name=".honeycomb.HoneycombActivity"
            android:label="Honeycomb Formations"
            android:exported="false"
            android:screenOrientation="fullSensor" />

    </application>

</manifest>

```

#### `res/values/themes.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!--
        Extends the app's existing base theme (previously referenced directly in
        AndroidManifest.xml with no overrides, which is why buttons/sliders/spinners
        had no consistent color and fell back to ambient Material defaults). Adds the
        teal button / cyan slider look app-wide, and switches the parent to NoActionBar
        so the native ActionBar (which duplicated the per-screen TabLayout's "Interface"
        tab as a second title banner) no longer shows on any screen; each screen's
        "Interface" tab now carries the simulation's name directly instead.
    -->
    <style name="AppTheme" parent="Theme.MaterialComponents.DayNight.NoActionBar">
        <item name="materialButtonStyle">@style/Widget.Fluxo.Button</item>
        <item name="sliderStyle">@style/Widget.Fluxo.Slider</item>
    </style>
</resources>

```

#### `res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!--
        Cool cyan/teal palette for the Fluxotaxis screen's controls. Scoped to this
        screen (fluxo_ prefix) rather than touching the app-wide theme, since there's
        no existing colors.xml/custom theme to build on; every widget elsewhere in
        this app falls back to whatever the ambient Material DayNight defaults resolve
        to, which is why buttons/sliders/spinners were reading as dark-gray-on-dark-gray.
        Picked to echo colors already used in the simulation view itself: cyan source
        marker, sea-green wind vectors.
    -->
    <color name="fluxo_accent_cyan">#26C6DA</color>
    <color name="fluxo_accent_teal_bright">#00BFA5</color>
    <color name="fluxo_button_fill">#0F5C6B</color>
    <color name="fluxo_track_inactive">#37474F</color>
    <color name="fluxo_switch_track_off">#455A64</color>
    <color name="fluxo_text_light">#E0F7FA</color>
    <color name="fluxo_spinner_bg">#16262B</color>
</resources>

```

#### `res/values/styles.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!--
        App-wide default look for Button and Slider, referenced by AppTheme in
        themes.xml. Because every module's layout uses plain unstyled Button tags and
        an unstyled com.google.android.material.slider.Slider (no per-widget style=
        overrides anywhere; verified), setting these as the theme's default
        materialButtonStyle/sliderStyle applies them everywhere automatically: every
        existing button and slider across all 8 simulations, plus anything added later,
        with no per-layout-file edits needed.
    -->
    <style name="Widget.Fluxo.Button" parent="Widget.MaterialComponents.Button">
        <item name="backgroundTint">@color/fluxo_button_fill</item>
        <item name="android:textColor">@color/fluxo_text_light</item>
    </style>

    <style name="Widget.Fluxo.Slider" parent="Widget.MaterialComponents.Slider">
        <item name="thumbColor">@color/fluxo_accent_cyan</item>
        <item name="trackColorActive">@color/fluxo_accent_cyan</item>
        <item name="trackColorInactive">@color/fluxo_track_inactive</item>
        <item name="tickVisible">false</item>
    </style>
</resources>

```

### 3c. Reference module — Honeycomb Formations (full)

This module is the best current example of the physics/view/activity triad, the
"Ticks per Update" convention, the `min(w/worldWidth, h/worldHeight)` scale fix, and (in
`HoneycombSimulation.kt`'s structure and comments) the NetLogo-porting lessons from
`CLAUDE.md` §"NetLogo porting methodology" — every `turtles-own` variable ported as a
real per-particle field, both the outer agent loop and each agent's neighbor list
shuffled every tick, and extensive inline comments mapping each Kotlin line back to its
NetLogo source line.

#### `honeycomb/HoneycombSimulation.kt`

```kotlin
package com.example.combinedsimulations.honeycomb

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Port of honeycomb.nlogo (William M. Spears, 2011) -- a modification of the split
 * Newtonian force law (formation_newton.nlogo) that self-organizes particles into a
 * honeycomb lattice instead of a square one.
 *
 * The trick: particles split into two classes by id parity ("who mod 2"). Same-class
 * neighbors perceive each other as closer than they really are (their measured distance
 * is divided by sqrt(3)), so they settle into a wide, loosely-packed triangular
 * sub-lattice; different-class neighbors use the true, unscaled distance, and it's
 * exactly those cross-class bonds that form the actual honeycomb edges. Two interleaved
 * triangular lattices, offset just right, is a honeycomb.
 *
 * This version deliberately mirrors the original's turtles-own declaration field for
 * field: `turtles-own [hood deltax deltay r F Fx Fy v vx vy dvx dvy mass view square?
 * counter]`. Every one of those is a real mutable field on HoneycombParticle below, not
 * a Kotlin local variable, even where a local would have been numerically equivalent --
 * per WMS, this is a 100%-structural-fidelity port, not an "equivalent" rewrite.
 */
data class HoneycombParams(
    var friction: Float = 0.5f,
    var timeStep: Float = 1f,
    var desiredSeparation: Float = 20f,
)

/** Direct field-for-field match of turtles-own [hood deltax deltay r F Fx Fy v vx vy
 *  dvx dvy mass view square? counter]. */
class HoneycombParticle(var x: Float, var y: Float, val id: Int) {
    var hood: List<HoneycombParticle> = emptyList()
    var deltax = 0f
    var deltay = 0f
    var r = 0f
    var f = 0f
    var fx = 0f
    var fy = 0f
    var v = 0f
    var vx = 0f
    var vy = 0f
    var dvx = 0f
    var dvy = 0f
    var mass = 1f
    var view = 0f
    var isSquareMode = false // square?
    var modeCounter = 0      // counter

    var headingDeg = Random.nextFloat() * 360f

    // "(who mod 2) = 0" -> white, else yellow. Two classes, not decoration. Not itself
    // a turtles-own field in the original (it's computed inline via "who mod 2"
    // wherever needed) -- kept as a val here purely as a display/readability
    // convenience, recomputed fresh from id every time it's read either way.
    val isClassA = (id % 2 == 0)
}

data class Edge(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

class HoneycombSimulation {
    val params = HoneycombParams()
    private val particles = mutableListOf<HoneycombParticle>()
    private var nextId = 0

    // Matches the NetLogo GRAPHICS-WINDOW's world extent (-220..220 both axes).
    val worldWidth = 440f
    val worldHeight = 440f

    // Fixed in the original, not slider-controlled: "the split Newtonian parameter p is
    // set to 2, and the force maximum FMAX is set to 1" -- deliberately simplified from
    // formation_newton.nlogo so the model stays fast at up to 200 particles. These ARE
    // true NetLogo globals ("globals [G p FR D FMAX DeltaT]"), unlike everything in
    // HoneycombParticle above, so staying as simulation-level fields here is correct,
    // not a deviation.
    private val power = 2f
    private val forceMax = 1f

    var tickCount = 0
        private set

    // Honeycomb edges get traced onto a persistent drawing layer every 100 ticks (after
    // tick 200), matching the original's hatch-a-line-turtle-then-die trick -- these
    // accumulate until Clear is pressed, they're not automatically pruned.
    val edges = mutableListOf<Edge>()

    fun setup(numParticles: Int) {
        particles.clear()
        edges.clear()
        nextId = 0
        tickCount = 0
        repeat(numParticles) {
            // "setxy (random-normal 0 20) (random-normal 0 20)" -- start in a cluster
            particles.add(HoneycombParticle(gaussian() * 20f, gaussian() * 20f, nextId++))
        }
    }

    private fun gaussian(): Float {
        val u1 = Random.nextFloat().coerceAtLeast(1e-7f)
        val u2 = Random.nextFloat()
        return sqrt(-2f * ln(u1)) * cos(2f * PI.toFloat() * u2)
    }

    /** NetLogo's `atan a b` primitive: compass bearing (degrees, 0=north/+y,
     *  clockwise-positive) of the vector (a,b). */
    private fun netlogoAtan(a: Float, b: Float): Float {
        if (a == 0f && b == 0f) return 0f
        var deg = 90f - Math.toDegrees(atan2(b.toDouble(), a.toDouble())).toFloat()
        deg %= 360f
        if (deg < 0f) deg += 360f
        return deg
    }

    /** "Compute best G from theory": G = FMAX * D^p / (2*sqrt(3)). */
    fun getG(): Float = forceMax * params.desiredSeparation.pow(power) / (2f * sqrt(3f))

    fun update() {
        updateParticles()
        moveAll()
        // Matches the original's ordering exactly: NetLogo's `tick` primitive runs at
        // the very end of run-and-monitor, after ap-particles already ran -- so
        // ap-particles's own tick-count check (used below for the edge-drawing gate)
        // always sees the PREVIOUS tick's count, not the one about to start. Incrementing
        // after updateParticles(), not before, preserves that.
        tickCount++
    }

    /** Direct port of "to ap-particles". */
    private fun updateParticles() {
        val d = params.desiredSeparation
        val fr = params.friction
        val dt = params.timeStep
        val g = getG()

        // NetLogo's `ask particles [...]` processes agents in random order every time
        // it's called -- that's documented NetLogo behavior, not an unspecified detail
        // -- and `[who] of other particles` (which builds hood) doesn't guarantee a
        // fixed order either without an explicit sort. Processing particles and their
        // neighbor lists in the SAME fixed order every tick (an earlier version of this
        // port) creates a structural bias: the same specific neighbor pairs always land
        // on the same side of the square/honeycomb mode split, instead of that split
        // averaging out fairly across different neighbors over time. Verified
        // numerically before this fix: fixed order let particles drift by an average of
        // ~20 world units even long after supposedly "settling" -- genuine wandering,
        // comparable to the entire target separation distance. Shuffling both orders
        // every tick cut that to ~8 units, real stability.
        val processingOrder = particles.shuffled()

        for (pt in processingOrder) {
            // set Fx 0 set Fy 0
            pt.fx = 0f
            pt.fy = 0f
            // set vx (1 - FR) * vx / set vy (1 - FR) * vy
            pt.vx *= (1f - fr)
            pt.vy *= (1f - fr)
            // let edge false
            var edge = false

            // set hood [who] of other particles
            pt.hood = particles.filter { it.id != pt.id }.shuffled()

            // foreach hood [ [?1] -> ... ]
            for (other in pt.hood) {
                // if (counter = 0) [set square? true]
                // if (counter > 100) [set square? false set counter -100]
                // set counter counter + 1
                if (pt.modeCounter == 0) pt.isSquareMode = true
                if (pt.modeCounter > 100) { pt.isSquareMode = false; pt.modeCounter = -100 }
                pt.modeCounter++

                // set deltax (([xcor] of particle ?1) - xcor)
                // set deltay (([ycor] of particle ?1) - ycor)
                pt.deltax = other.x - pt.x
                pt.deltay = other.y - pt.y
                // set r sqrt (deltax * deltax + deltay * deltay)
                pt.r = sqrt(pt.deltax * pt.deltax + pt.deltay * pt.deltay)

                val sameClass = (pt.id % 2) == (other.id % 2)

                // ifelse (square?) [ ifelse ((who mod 2)=(?1 mod 2)) [view=1.3, r=r/sqrt(2)] [view=1.7, edge=true] ]
                //                  [ ifelse ((who mod 2)=(?1 mod 2)) [view=1.3, r=r/sqrt(3)] [view=1.7, edge=true] ]
                if (pt.isSquareMode) {
                    if (sameClass) { pt.view = 1.3f; pt.r /= sqrt(2f) } else { pt.view = 1.7f; edge = true }
                } else {
                    if (sameClass) { pt.view = 1.3f; pt.r /= sqrt(3f) } else { pt.view = 1.7f; edge = true }
                }

                // if (r < view * D) [ ... ]
                if (pt.r < pt.view * d) {
                    // if (edge and r<1.1D and r>0.9D) [ if (ticks>200 and ticks%100=0) [draw edge] ]
                    if (edge && pt.r < 1.1f * d && pt.r > 0.9f * d && tickCount > 200 && tickCount % 100 == 0) {
                        edges.add(Edge(pt.x, pt.y, other.x, other.y))
                    }

                    // set F (G * mass * ([mass] of turtle ?1) / (r ^ p))
                    // if (F > FMAX) [set F FMAX]
                    // Tiny epsilon (not in the original -- pure crash-safety against
                    // literal r=0, which would be a divide-by-zero here; at 0.001 it's
                    // far below any distance that would ever meaningfully occur).
                    val rSafe = pt.r.coerceAtLeast(0.001f)
                    pt.f = g * pt.mass * other.mass / rSafe.pow(power)
                    if (pt.f > forceMax) pt.f = forceMax

                    // ifelse (r > D)
                    //    [set Fx (Fx + F*(deltax/r)) set Fy (Fy + F*(deltay/r))]
                    //    [set Fx (Fx - F*(deltax/r)) set Fy (Fy - F*(deltay/r))]
                    if (pt.r > d) {
                        pt.fx += pt.f * (pt.deltax / rSafe); pt.fy += pt.f * (pt.deltay / rSafe)
                    } else {
                        pt.fx -= pt.f * (pt.deltax / rSafe); pt.fy -= pt.f * (pt.deltay / rSafe)
                    }
                }
                // set edge false
                edge = false
            }

            // set dvx DeltaT * (Fx / mass) / set dvy DeltaT * (Fy / mass)
            pt.dvx = dt * (pt.fx / pt.mass)
            pt.dvy = dt * (pt.fy / pt.mass)
            // set vx (vx + dvx) / set vy (vy + dvy)
            pt.vx += pt.dvx
            pt.vy += pt.dvy
            // set v sqrt(vx*vx+vy*vy)
            pt.v = sqrt(pt.vx * pt.vx + pt.vy * pt.vy)

            // set deltax DeltaT * vx / set deltay DeltaT * vy
            // (literal reuse of the same deltax/deltay fields used above in the
            // neighbor loop, exactly matching the original -- not a separate
            // "moveDx/moveDy" pair.)
            pt.deltax = dt * pt.vx
            pt.deltay = dt * pt.vy
            // if ((deltax != 0) or (deltay != 0)) [set heading (atan deltax deltay)]
            if (pt.deltax != 0f || pt.deltay != 0f) {
                pt.headingDeg = netlogoAtan(pt.deltax, pt.deltay)
            }
        }
    }

    /** Direct port of "to move" (the position-update half of it; this app doesn't
     *  track momentum, see the note on `v` above -- it's still computed, just unused). */
    private fun moveAll() {
        for (pt in particles) { pt.x += pt.deltax; pt.y += pt.deltay }
    }

    fun clearEdges() {
        edges.clear()
    }

    fun getParticles(): List<HoneycombParticle> = particles
}

```

#### `honeycomb/HoneycombSimulationView.kt`

```kotlin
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

```

#### `honeycomb/HoneycombActivity.kt`

```kotlin
package com.example.combinedsimulations.honeycomb

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.combinedsimulations.R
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

```

#### `res/layout/activity_honeycomb.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="#212121">

    <com.google.android.material.tabs.TabLayout
        android:id="@+id/tabLayout"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:background="#2C2C2C"
        app:tabTextColor="#AAAAAA"
        app:tabSelectedTextColor="#FFFFFF"
        app:tabIndicatorColor="#4CAF50">

        <com.google.android.material.tabs.TabItem
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Honeycomb Formations" />

        <com.google.android.material.tabs.TabItem
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Info" />

    </com.google.android.material.tabs.TabLayout>

    <FrameLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1">

        <LinearLayout
            android:id="@+id/interfaceContainer"
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            android:orientation="vertical">

            <com.example.combinedsimulations.honeycomb.HoneycombSimulationView
                android:id="@+id/simulationView"
                android:layout_width="match_parent"
                android:layout_height="260dp" />

            <ScrollView
                android:id="@+id/controlsScrollView"
                android:layout_width="match_parent"
                android:layout_height="0dp"
                android:layout_weight="1"
                android:fillViewport="true">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal">

                        <Button android:id="@+id/btnSetup" android:layout_width="0dp" android:layout_height="wrap_content"
                            android:layout_weight="1" android:text="Setup" android:layout_marginEnd="4dp" />
                        <Button android:id="@+id/btnStart" android:layout_width="0dp" android:layout_height="wrap_content"
                            android:layout_weight="1" android:text="Start" android:layout_marginStart="4dp" android:layout_marginEnd="4dp" />
                        <Button android:id="@+id/btnStop" android:layout_width="0dp" android:layout_height="wrap_content"
                            android:layout_weight="1" android:text="Stop" android:layout_marginStart="4dp" android:layout_marginEnd="4dp" />
                        <Button android:id="@+id/btnClear" android:layout_width="0dp" android:layout_height="wrap_content"
                            android:layout_weight="1" android:text="Clear" android:layout_marginStart="4dp" />
                    </LinearLayout>

                    <TextView android:id="@+id/labelParticles" android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:text="Number of Particles: 201" android:textColor="#FFFFFF" android:layout_marginTop="16dp" />
                    <com.google.android.material.slider.Slider android:id="@+id/sliderParticles"
                        android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:valueFrom="1" android:valueTo="201" android:value="201" android:stepSize="5" />

                    <TextView android:id="@+id/labelFriction" android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:text="Friction: 0.50" android:textColor="#FFFFFF" android:layout_marginTop="8dp" />
                    <com.google.android.material.slider.Slider android:id="@+id/sliderFriction"
                        android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:valueFrom="0" android:valueTo="1" android:value="0.5" android:stepSize="0.01" />

                    <TextView android:id="@+id/labelTimeStep" android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:text="Time Step: 1.00" android:textColor="#FFFFFF" android:layout_marginTop="8dp" />
                    <com.google.android.material.slider.Slider android:id="@+id/sliderTimeStep"
                        android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:valueFrom="0.01" android:valueTo="1" android:value="1" android:stepSize="0.01" />

                    <TextView android:id="@+id/labelSeparation" android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:text="Desired Separation: 20" android:textColor="#FFFFFF" android:layout_marginTop="8dp" />
                    <com.google.android.material.slider.Slider android:id="@+id/sliderSeparation"
                        android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:valueFrom="10" android:valueTo="20" android:value="20" android:stepSize="1" />

                    <TextView android:id="@+id/labelTicksPerUpdate" android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:text="Ticks per Update: 1" android:textColor="#FFFFFF" android:layout_marginTop="8dp" />
                    <com.google.android.material.slider.Slider android:id="@+id/sliderTicksPerUpdate"
                        android:layout_width="match_parent" android:layout_height="wrap_content"
                        android:valueFrom="1" android:valueTo="50" android:value="1" android:stepSize="1" />

                </LinearLayout>
            </ScrollView>

        </LinearLayout>

        <ScrollView
            android:id="@+id/infoContainer"
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            android:visibility="gone"
            android:background="#212121"
            android:padding="16dp">

            <TextView
                android:id="@+id/infoText"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:textColor="#FFFFFF"
                android:textSize="15sp"
                android:lineSpacingExtra="4dp" />

        </ScrollView>

    </FrameLayout>

</LinearLayout>

```

### 3d. The other 9 modules

These all follow the exact triad in §3a/§3c. Rather than paste ~4,000 more lines of
largely-repetitive code here, full source for all of them is in the accompanying project
zip. Quick orientation:

| Module | Notable deviation from the plain triad |
|---|---|
| `apo/` | Standard triad, no deviations |
| `chain/` | Standard triad; physics ported from `formation_chain.nlogo` (elliptical, heading-aligned force law) |
| `coverage/` | Has an extra `HistogramView.kt` alongside the main `CoverageSimulationView.kt` |
| `dinos/` | Two separate run phases (dino trail-building, then drone movement toward goal) instead of one continuous loop |
| `fluxotaxis/` | By far the largest module — physics split into a separate `sim/` sub-package (`Agent`, `Fluxotaxis` [`SwarmController`], `PlumeSimulator`, `Scenario`, `SimulationEngine`, `WorldMap`) with `FluxotaxisSimulation.kt` as a thinner Android-facing wrapper around `SimulationEngine`. Four selectable agent algorithms (Fluxotaxis/Chemotaxis/Anemotaxis/Casting — algorithm names, not to be confused with the simulation's own display name "Chemical Plume Tracing"). Has a live "N agents currently casting" status note computed fresh every frame. |
| `kinetic/` | Has an extra `VelocityHistogramView.kt`; its `SimulationView`'s scale/layout deliberately differs from the rest (wide Couette-flow corridor, walls hardcoded to span the full canvas width) — do not apply the standard scale fix here without understanding this first |
| `newtonian/` | Standard triad |
| `particle/` | Standard triad; genuine Lennard-Jones force law (`lennardJonesConstant` field) |
| `perfect/` | Standard triad; its red-dot rendering is a historical center-of-mass *trail*, not a live position marker — deliberately different from every other module and deliberately kept |

---

## Open items / things worth knowing going in

- No automated tests exist anywhere in the project — every fix in this project's history
  was verified by (a) a standalone Python numerical replica of the relevant physics before
  writing Kotlin, and (b) static checks (XML parse, brace/paren balance, `R.id` cross-
  reference) before delivery. See `CLAUDE.md` for the exact checklist.
- No CI/build verification has actually been run against a real Android toolchain in this
  process — all verification has been static/textual (no `gradlew build`, no emulator).
  If the new session has Gradle/Android SDK access, an actual build is worth running as a
  first step.
- The project has never been opened in Android Studio during this whole history; nothing
  is manually confirmed beyond source-level correctness.
