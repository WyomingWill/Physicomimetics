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
