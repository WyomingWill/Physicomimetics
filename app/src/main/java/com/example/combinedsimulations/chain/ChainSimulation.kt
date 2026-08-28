package com.example.combinedsimulations.chain

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Port of formation_chain.nlogo (William M. Spears and Diana F. Spears, 2011) --
 * "an extension of formation_newton.nlogo" (this app's Split Newtonian Formation
 * module). The difference: instead of a circularly symmetric force law (same
 * magnitude regardless of direction), this uses an ELLIPTICAL force law whose major
 * axis is aligned with each particle's own heading. That single change is enough to
 * turn a 2D lattice-forming swarm into a chain-forming one -- particles attract freely
 * along their direction of travel but repel strongly to the sides, so instead of
 * spreading into a grid they string out single-file.
 */
data class ChainParams(
    var majorAxis: Float = 1000f,
    var minorAxis: Float = 1f,
    var power: Float = 2f,
    var forceMaximum: Float = 1f,
    var friction: Float = 0.5f,
    var timeStep: Float = 0.25f,
    var desiredSeparation: Float = 15f,
    var obstacleForce: Float = 20f,
)

class ChainParticle(var x: Float, var y: Float, val id: Int) {
    var vx = 0f
    var vy = 0f
    var headingDeg = Random.nextFloat() * 360f // "Everyone has a random heading"
    var fx = 0f
    var fy = 0f
    var moveDx = 0f
    var moveDy = 0f
    val mass = 1f
}

class ChainObstacle(var x: Float, var y: Float, val id: Int) {
    var vx = 0f
    var vy = 0f
    var fx = 0f
    var fy = 0f
    var moveDx = 0f
    var moveDy = 0f
    val mass = 100000f // "heavy" in the original
}

class ChainSimulation {
    val params = ChainParams()
    private val particles = mutableListOf<ChainParticle>()
    private val obstacles = mutableListOf<ChainObstacle>()
    private var nextId = 0

    // Matches the NetLogo GRAPHICS-WINDOW's actual world extent (-310..310 both axes).
    val worldWidth = 620f
    val worldHeight = 620f

    var centerOfMassX = 0f
        private set
    var centerOfMassY = 0f
        private set

    // The initial center of mass is fixed at setup time and never recomputed --
    // rendered as the large yellow circle. centerOfMassX/Y above is the live one,
    // recomputed every tick -- rendered as the small red dot.
    var initialCenterOfMassX = 0f
        private set
    var initialCenterOfMassY = 0f
        private set

    // "Max Distance" monitor: the largest pairwise distance EVER observed between any
    // two particles, not the current max -- a running high-water mark, matching the
    // original's `maxr` global (only reset at setup).
    var maxDistance = 0f
        private set

    // Underlying computation only, deliberately not surfaced in the UI (matches this
    // app's other formation modules, where these are computed but no longer displayed).
    // Ported from the original's `move` procedure: total linear momentum (x/y) and
    // total angular momentum of the swarm about its own center of mass. The original
    // breaks conservation of both deliberately (see the Info tab) -- an elliptical,
    // heading-dependent force law isn't symmetric the way a circular one is, so
    // particles don't necessarily receive equal-and-opposite forces.
    var totalLinearMomentumX = 0f
        private set
    var totalLinearMomentumY = 0f
        private set
    var totalAngularMomentum = 0f
        private set

    fun setup(numParticles: Int) {
        particles.clear()
        obstacles.clear()
        nextId = 0
        maxDistance = 0f
        repeat(numParticles) {
            // "setxy (random-normal 0 4) (random-normal 0 4)" -- start in a cluster
            particles.add(ChainParticle(gaussian() * 4f, gaussian() * 4f, nextId++))
        }
        updateCenterOfMass()
        initialCenterOfMassX = centerOfMassX
        initialCenterOfMassY = centerOfMassY
    }

    /** Box-Muller normal RV, standing in for NetLogo's random-normal primitive. */
    private fun gaussian(): Float {
        val u1 = Random.nextFloat().coerceAtLeast(1e-7f)
        val u2 = Random.nextFloat()
        return (sqrt(-2f * ln(u1)) * cos(2f * PI.toFloat() * u2))
    }

    /** NetLogo's `atan a b` primitive: the compass bearing (degrees, 0=north/+y,
     *  clockwise-positive) of the vector (a,b). NOT the same argument order or range
     *  as standard atan2 -- this is the actual formula NetLogo uses internally. */
    private fun netlogoAtan(a: Float, b: Float): Float {
        if (a == 0f && b == 0f) return 0f
        var deg = 90f - Math.toDegrees(atan2(b.toDouble(), a.toDouble())).toFloat()
        deg %= 360f
        if (deg < 0f) deg += 360f
        return deg
    }

    fun update() {
        updateParticles()
        updateObstacles()
        moveAll()
        // Order matters here, matching the original exactly: `move` (which is what
        // computes lmx/lmy/angular_mom in formation_chain.nlogo) runs while
        // center_of_mass_x/y still holds the *previous* tick's value -- the center of
        // mass isn't refreshed until after. So this has to run before
        // updateCenterOfMass(), not after.
        updateMomentum()
        updateCenterOfMass()
    }

    private fun updateParticles() {
        val a2 = (params.majorAxis * params.majorAxis) / 4f
        val b2 = (params.minorAxis * params.minorAxis) / 4f
        val p = params.power
        val fmax = params.forceMaximum
        val fr = params.friction
        val dt = params.timeStep
        val d = params.desiredSeparation
        val obstacleF = params.obstacleForce
        val g = 0.3f * fmax * d.pow(p) // "Compute best G from theory!"

        for (pt in particles) {
            pt.fx = 0f
            pt.fy = 0f
            pt.vx *= (1f - fr)
            pt.vy *= (1f - fr)

            for (other in particles) {
                if (other.id == pt.id) continue
                val dx = other.x - pt.x
                val dy = other.y - pt.y
                val r = sqrt(dx * dx + dy * dy)
                if (r > maxDistance) maxDistance = r
                if (r < d) {
                    val rSafe = r.coerceAtLeast(0.01f)
                    var f = g * pt.mass * other.mass / rSafe.pow(p)
                    if (f > fmax) f = fmax
                    val theta = netlogoAtan(dy, dx) // "atan deltay deltax"
                    val angleRad = Math.toRadians((pt.headingDeg + theta).toDouble())
                    val c1 = sin(angleRad).toFloat()
                    val s1 = cos(angleRad).toFloat()
                    val dradius = sqrt(1f / ((c1 * c1 / a2) + (s1 * s1 / b2)))
                    if (r > dradius) {
                        pt.fx += f * (dx / rSafe); pt.fy += f * (dy / rSafe)
                    } else {
                        pt.fx -= f * (dx / rSafe); pt.fy -= f * (dy / rSafe)
                    }
                }
            }

            for (obs in obstacles) {
                val dx = obs.x - pt.x
                val dy = obs.y - pt.y
                val r = sqrt(dx * dx + dy * dy)
                if (r <= obstacleF) {
                    val rSafe = r.coerceAtLeast(0.01f)
                    val f = obstacleF - r
                    pt.fx -= f * (dx / rSafe); pt.fy -= f * (dy / rSafe)
                }
            }

            val dvx = dt * (pt.fx / pt.mass)
            val dvy = dt * (pt.fy / pt.mass)
            pt.vx += dvx
            pt.vy += dvy

            pt.moveDx = dt * pt.vx
            pt.moveDy = dt * pt.vy
            if (pt.moveDx != 0f || pt.moveDy != 0f) {
                pt.headingDeg = netlogoAtan(pt.moveDx, pt.moveDy) // "atan deltax deltay"
            }
        }
    }

    private fun updateObstacles() {
        val fr = params.friction
        val dt = params.timeStep
        val obstacleF = params.obstacleForce
        for (obs in obstacles) {
            obs.fx = 0f
            obs.fy = 0f
            obs.vx *= (1f - fr)
            obs.vy *= (1f - fr)

            for (pt in particles) {
                val dx = pt.x - obs.x
                val dy = pt.y - obs.y
                val r = sqrt(dx * dx + dy * dy)
                if (r <= obstacleF) {
                    val rSafe = r.coerceAtLeast(0.01f)
                    val f = obstacleF - r
                    obs.fx -= f * (dx / rSafe); obs.fy -= f * (dy / rSafe)
                }
            }

            val dvx = dt * (obs.fx / obs.mass)
            val dvy = dt * (obs.fy / obs.mass)
            obs.vx += dvx
            obs.vy += dvy
            obs.moveDx = dt * obs.vx
            obs.moveDy = dt * obs.vy
        }
    }

    private fun moveAll() {
        for (pt in particles) { pt.x += pt.moveDx; pt.y += pt.moveDy }
        for (obs in obstacles) { obs.x += obs.moveDx; obs.y += obs.moveDy }
    }

    private fun updateCenterOfMass() {
        // Matches the original: computed from particles only, not obstacles.
        if (particles.isEmpty()) { centerOfMassX = 0f; centerOfMassY = 0f; return }
        var sx = 0f; var sy = 0f; var sm = 0f
        for (pt in particles) { sx += pt.x * pt.mass; sy += pt.y * pt.mass; sm += pt.mass }
        centerOfMassX = sx / sm
        centerOfMassY = sy / sm
    }

    /** Port of the momentum portion of the original's `move` procedure. Only sums over
     *  particles, not obstacles -- matches the original: `move` technically runs on
     *  every turtle (obstacles included), but `total_lmx`/`total_lmy`/
     *  `total_angular_mom` only ever sum `[...] of particles`, so an obstacle's
     *  momentum values are computed and immediately discarded in the original too. */
    private fun updateMomentum() {
        totalLinearMomentumX = 0f
        totalLinearMomentumY = 0f
        totalAngularMomentum = 0f

        for (pt in particles) {
            totalLinearMomentumX += pt.mass * pt.vx
            totalLinearMomentumY += pt.mass * pt.vy

            val leverArmX = pt.x - centerOfMassX
            val leverArmY = pt.y - centerOfMassY
            // Same disclosed simplification as elsewhere in this port: the original's
            // `theta` is a persistent per-turtle field only updated when this guard
            // holds, so a stale value could in principle get reused. This computes
            // fresh each time and treats a false guard as "no contribution this tick"
            // instead -- unobservable in practice, since vx/vy and the lever arm are
            // essentially never exactly zero once the swarm is moving.
            if ((pt.vx != 0f || pt.vy != 0f) && (leverArmX != 0f || leverArmY != 0f)) {
                val leverArmR = sqrt(leverArmX * leverArmX + leverArmY * leverArmY)
                val v = sqrt(pt.vx * pt.vx + pt.vy * pt.vy)
                val momentumBearing = netlogoAtan(pt.mass * pt.vy, pt.mass * pt.vx)
                val leverBearing = netlogoAtan(leverArmY, leverArmX)
                val theta = momentumBearing - leverBearing
                totalAngularMomentum += leverArmR * pt.mass * v * sin(Math.toRadians(theta.toDouble())).toFloat()
            }
        }
    }

    /** Port of "one-is-born": clones a random existing particle nearby. */
    fun addParticle() {
        if (particles.isEmpty()) return
        val template = particles.random()
        val x = template.x + gaussian() * 0.1f
        val y = template.y + gaussian() * 0.1f
        particles.add(ChainParticle(x, y, nextId++))
    }

    /** Port of "one-dies": removes a random particle, never the last one. */
    fun removeParticle() {
        if (particles.size > 1) particles.remove(particles.random())
    }

    fun addObstacle(x: Float, y: Float) {
        obstacles.add(ChainObstacle(x, y, nextId++))
    }

    fun clearObstacles() {
        obstacles.clear()
    }

    fun getParticles(): List<ChainParticle> = particles
    fun getObstacles(): List<ChainObstacle> = obstacles
}
