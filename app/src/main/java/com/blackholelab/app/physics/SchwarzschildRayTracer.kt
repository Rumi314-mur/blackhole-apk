package com.blackholelab.app.physics

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure JVM Double-precision 2D Schwarzschild null-geodesic ray tracer.
 *
 * Integrates the exact Binet equation for photons in Schwarzschild geometry (rg = GM/c^2 = 1):
 *   d^2u / dphi^2 = 3 * u^2 - u,   where u = rg / r.
 *
 * Local launch convention for a static emitter at (r0, 0):
 * - alphaDeg is measured from the outward radial direction (+X) toward positive azimuth (+Y):
 *   0 deg   = straight outward radial
 *   90 deg  = tangential (+Y)
 *   180 deg = straight inward radial toward the black hole
 * - Impact parameter: b / rg = r0 * |sin(alpha)| / sqrt(1 - 2 / r0).
 * - Arrow drag length in the UI aids aiming only; photons always travel at c and follow null geodesics.
 */
object SchwarzschildRayTracer {

    const val DEFAULT_EMITTER_R0_RG: Double = 30.0
    const val HORIZON_RG: Double = 2.0
    const val PHOTON_SPHERE_RG: Double = 3.0
    val CRITICAL_IMPACT_PARAMETER_RG: Double = 3.0 * sqrt(3.0) // ~5.1961524227 rg

    const val DEFAULT_STEP_PHI: Double = 0.0025
    const val DEFAULT_MAX_STEPS: Int = 12_000
    const val DEFAULT_ESCAPE_RADIUS_RG: Double = 55.0
    const val HORIZON_TOLERANCE_RG: Double = 0.005

    enum class RayOutcome {
        CAPTURED,
        ESCAPED,
        TRACE_LIMIT_REACHED
    }

    data class RayPoint(
        val xRg: Double,
        val yRg: Double
    )

    data class PhotonTraceResult(
        val emitterR0Rg: Double,
        val launchAngleDeg: Double,
        val impactParameterRg: Double,
        val outcome: RayOutcome,
        val points: List<RayPoint>,
        val minRadiusRg: Double,
        val totalAzimuthRad: Double,
        val stepsTaken: Int
    )

    /**
     * Computes impact parameter b / rg for a static emitter at r0 (in rg) and local angle alphaDeg
     * measured from outward radial (+X) toward positive azimuth (+Y).
     */
    fun impactParameterFromAngleDeg(r0Rg: Double, alphaDeg: Double): Double {
        require(r0Rg > HORIZON_RG) { "Emitter must lie outside the horizon (r0 > 2 rg)." }
        val alphaRad = Math.toRadians(alphaDeg)
        val lapse = sqrt(1.0 - 2.0 / r0Rg)
        return r0Rg * abs(sin(alphaRad)) / lapse
    }

    /**
     * Computes the inward local launch angle (in degrees, between 90 and 180) corresponding to a
     * given impact parameter b / rg from a static emitter at r0Rg.
     */
    fun inwardAngleDegFromImpactParameter(r0Rg: Double, impactParameterRg: Double): Double {
        require(r0Rg > HORIZON_RG) { "Emitter must lie outside the horizon (r0 > 2 rg)." }
        val lapse = sqrt(1.0 - 2.0 / r0Rg)
        val sinAlpha = (impactParameterRg * lapse / r0Rg).coerceIn(0.0, 1.0)
        return 180.0 - Math.toDegrees(asin(sinAlpha))
    }

    /**
     * Normalizes an angle to (-180, 180] degrees.
     */
    fun normalizeAngleDeg(angleDeg: Double): Double {
        var a = ((angleDeg + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        if (a <= -180.0) a += 360.0
        return a
    }

    /**
     * Traces a light ray launched from a static emitter at (r0Rg, 0) at local angle alphaDeg.
     */
    fun traceFromLocalAngle(
        alphaDeg: Double,
        r0Rg: Double = DEFAULT_EMITTER_R0_RG,
        stepPhi: Double = DEFAULT_STEP_PHI,
        maxSteps: Int = DEFAULT_MAX_STEPS,
        escapeRadiusRg: Double = DEFAULT_ESCAPE_RADIUS_RG,
        maxStoredPoints: Int = 600
    ): PhotonTraceResult {
        require(r0Rg > HORIZON_RG + HORIZON_TOLERANCE_RG) { "Emitter must be outside the horizon." }
        require(stepPhi > 0.0) { "Step size must be positive." }
        require(maxSteps > 0) { "Max steps must be positive." }

        val normDeg = normalizeAngleDeg(alphaDeg)
        val alphaRad = Math.toRadians(normDeg)
        val sinA = sin(alphaRad)
        val cosA = cos(alphaRad)

        // Handle exactly (or numerically) radial shots separately to avoid dividing by sin(alpha) == 0
        if (abs(sinA) < 1e-9) {
            return traceRadialShot(
                r0Rg = r0Rg,
                launchAngleDeg = normDeg,
                inward = cosA < 0.0,
                escapeRadiusRg = escapeRadiusRg
            )
        }

        val u0 = 1.0 / r0Rg
        val lapse = sqrt(1.0 - 2.0 * u0)
        val absSin = abs(sinA)
        val bRg = r0Rg * absSin / lapse
        val phiSign = if (sinA >= 0.0) 1.0 else -1.0

        // From (du/dphi)^2 = 1/b^2 - u^2(1 - 2u) = u0^2(1 - 2u0) * cot^2(alpha):
        // Integrating in positive pseudo-azimuth phiTilde >= 0 with actual phi = phiSign * phiTilde:
        // Inward (cosA < 0) => r decreases => u increases => du/dphiTilde > 0
        // Outward (cosA > 0) => r increases => u decreases => du/dphiTilde < 0
        var u = u0
        var du = -u0 * lapse * (cosA / absSin)
        var phiTilde = 0.0

        val uHorizon = 1.0 / (HORIZON_RG + HORIZON_TOLERANCE_RG)
        val uEscape = 1.0 / escapeRadiusRg

        val rawPoints = ArrayList<RayPoint>(min(maxSteps, 1024))
        rawPoints.add(RayPoint(r0Rg, 0.0))

        var minR = r0Rg
        var outcome = RayOutcome.TRACE_LIMIT_REACHED
        var stepsTaken = 0
        val recordStride = maxOf(1, maxSteps / maxStoredPoints)

        for (step in 1..maxSteps) {
            // Classic 4th-order Runge-Kutta for:
            //   du/dphi = v
            //   dv/dphi = 3*u^2 - u
            val k1u = du
            val k1v = 3.0 * u * u - u

            val u2 = u + 0.5 * stepPhi * k1u
            val v2 = du + 0.5 * stepPhi * k1v
            val k2u = v2
            val k2v = 3.0 * u2 * u2 - u2

            val u3 = u + 0.5 * stepPhi * k2u
            val v3 = du + 0.5 * stepPhi * k2v
            val k3u = v3
            val k3v = 3.0 * u3 * u3 - u3

            val u4 = u + stepPhi * k3u
            val v4 = du + stepPhi * k3v
            val k4u = v4
            val k4v = 3.0 * u4 * u4 - u4

            u += (stepPhi / 6.0) * (k1u + 2.0 * k2u + 2.0 * k3u + k4u)
            du += (stepPhi / 6.0) * (k1v + 2.0 * k2v + 2.0 * k3v + k4v)
            phiTilde += stepPhi
            stepsTaken = step

            val actualPhi = phiSign * phiTilde

            if (!u.isFinite() || u >= uHorizon) {
                // Clamp final point cleanly onto the event horizon circle
                val rEnd = HORIZON_RG
                minR = min(minR, rEnd)
                rawPoints.add(RayPoint(rEnd * cos(actualPhi), rEnd * sin(actualPhi)))
                outcome = RayOutcome.CAPTURED
                break
            }

            if (u <= uEscape && du < 0.0) {
                val rEnd = if (u > 0.0) min(1.0 / u, escapeRadiusRg) else escapeRadiusRg
                rawPoints.add(RayPoint(rEnd * cos(actualPhi), rEnd * sin(actualPhi)))
                outcome = RayOutcome.ESCAPED
                break
            }

            val rNow = 1.0 / u
            if (rNow < minR) minR = rNow

            if (step % recordStride == 0 || rNow < 8.0 && step % maxOf(1, recordStride / 4) == 0) {
                rawPoints.add(RayPoint(rNow * cos(actualPhi), rNow * sin(actualPhi)))
            }
        }

        if (outcome == RayOutcome.TRACE_LIMIT_REACHED && u > 0.0 && u.isFinite()) {
            val rEnd = 1.0 / u
            val actualPhi = phiSign * phiTilde
            rawPoints.add(RayPoint(rEnd * cos(actualPhi), rEnd * sin(actualPhi)))
        }

        val sampled = downsamplePreserveEnds(rawPoints, maxStoredPoints)
        return PhotonTraceResult(
            emitterR0Rg = r0Rg,
            launchAngleDeg = normDeg,
            impactParameterRg = bRg,
            outcome = outcome,
            points = sampled,
            minRadiusRg = minR,
            totalAzimuthRad = phiTilde,
            stepsTaken = stepsTaken
        )
    }

    /**
     * Convenience wrapper to launch an inward ray with a specified impact parameter b / rg
     * from r0Rg (useful for numerical tests and guided sample shots).
     */
    fun traceInwardByImpactParameter(
        impactParameterRg: Double,
        r0Rg: Double = DEFAULT_EMITTER_R0_RG,
        stepPhi: Double = DEFAULT_STEP_PHI,
        maxSteps: Int = DEFAULT_MAX_STEPS,
        escapeRadiusRg: Double = DEFAULT_ESCAPE_RADIUS_RG
    ): PhotonTraceResult {
        val alphaDeg = inwardAngleDegFromImpactParameter(r0Rg, impactParameterRg)
        return traceFromLocalAngle(
            alphaDeg = alphaDeg,
            r0Rg = r0Rg,
            stepPhi = stepPhi,
            maxSteps = maxSteps,
            escapeRadiusRg = escapeRadiusRg
        )
    }

    private fun traceRadialShot(
        r0Rg: Double,
        launchAngleDeg: Double,
        inward: Boolean,
        escapeRadiusRg: Double
    ): PhotonTraceResult {
        val samples = 64
        val points = ArrayList<RayPoint>(samples + 1)
        val endR = if (inward) HORIZON_RG else escapeRadiusRg
        for (i in 0..samples) {
            val t = i.toDouble() / samples.toDouble()
            val r = r0Rg + (endR - r0Rg) * t
            points.add(RayPoint(r, 0.0))
        }
        return PhotonTraceResult(
            emitterR0Rg = r0Rg,
            launchAngleDeg = launchAngleDeg,
            impactParameterRg = 0.0,
            outcome = if (inward) RayOutcome.CAPTURED else RayOutcome.ESCAPED,
            points = points,
            minRadiusRg = if (inward) HORIZON_RG else r0Rg,
            totalAzimuthRad = 0.0,
            stepsTaken = samples
        )
    }

    private fun downsamplePreserveEnds(
        points: List<RayPoint>,
        maxCount: Int
    ): List<RayPoint> {
        if (points.size <= maxCount || maxCount < 2) return points
        val out = ArrayList<RayPoint>(maxCount)
        val lastIdx = points.lastIndex
        val step = lastIdx.toDouble() / (maxCount - 1).toDouble()
        for (i in 0 until maxCount - 1) {
            out.add(points[(i * step).toInt()])
        }
        out.add(points[lastIdx])
        return out
    }

    /**
     * Helper to compute launch angle in degrees from a drag vector (dx, dy) in world coordinates
     * (where +X is outward radial from the emitter at (r0, 0) and +Y is positive azimuth).
     */
    fun angleDegFromWorldVector(dx: Double, dy: Double): Double? {
        if (hypot(dx, dy) < 1e-6) return null
        return normalizeAngleDeg(Math.toDegrees(atan2(dy, dx)))
    }
}
