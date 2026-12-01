package com.blackholelab.app.physics

import com.blackholelab.app.physics.SchwarzschildRayTracer.RayOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * JVM unit tests for 2D Schwarzschild photon trajectories (Master Prompt Section 6, Test 2).
 *
 * Verifies:
 * 1. Inward launch from r0 = 30 rg with b = 5.0 rg is CAPTURED; b = 5.4 rg ESCAPES
 *    (critical impact parameter b_c = 3 * sqrt(3) rg ~ 5.19615 rg).
 * 2. Outcome and trajectory converge as RK4 step size is reduced.
 * 3. Inward radial, outward radial, grazing capture/escape, and numerical trace-limit cases
 *    are handled accurately and distinctly.
 */
class SchwarzschildRayTracerTest {

    @Test
    fun impactParameter50_isCaptured_and54_escapes() {
        val captured = SchwarzschildRayTracer.traceInwardByImpactParameter(
            impactParameterRg = 5.0,
            r0Rg = 30.0
        )
        val escaped = SchwarzschildRayTracer.traceInwardByImpactParameter(
            impactParameterRg = 5.4,
            r0Rg = 30.0
        )

        assertEquals(5.0, captured.impactParameterRg, 1e-6)
        assertEquals(5.4, escaped.impactParameterRg, 1e-6)
        assertEquals(RayOutcome.CAPTURED, captured.outcome)
        assertEquals(RayOutcome.ESCAPED, escaped.outcome)
        assertTrue("Escaped ray should remain outside photon sphere r > 3 rg", escaped.minRadiusRg > 3.0)
        assertTrue("Captured ray should reach horizon r <= 2.01 rg", captured.minRadiusRg <= 2.01)
    }

    @Test
    fun criticalImpactParameter_separatesGrazingCaptureAndEscape() {
        val bc = 3.0 * sqrt(3.0)
        val justInside = SchwarzschildRayTracer.traceInwardByImpactParameter(
            impactParameterRg = bc - 0.03,
            r0Rg = 30.0,
            stepPhi = 0.001,
            maxSteps = 25_000
        )
        val justOutside = SchwarzschildRayTracer.traceInwardByImpactParameter(
            impactParameterRg = bc + 0.03,
            r0Rg = 30.0,
            stepPhi = 0.001,
            maxSteps = 25_000
        )

        assertEquals(RayOutcome.CAPTURED, justInside.outcome)
        assertEquals(RayOutcome.ESCAPED, justOutside.outcome)
        // Grazing ray should experience substantial gravitational deflection (> 180 deg total azimuth)
        assertTrue(
            "Grazing escaping ray should sweep > pi rad, got ${justOutside.totalAzimuthRad}",
            justOutside.totalAzimuthRad > Math.PI
        )
    }

    @Test
    fun pathConverges_asStepSizeIsReduced() {
        val coarse = SchwarzschildRayTracer.traceInwardByImpactParameter(
            impactParameterRg = 5.4,
            r0Rg = 30.0,
            stepPhi = 0.02,
            maxSteps = 5_000
        )
        val medium = SchwarzschildRayTracer.traceInwardByImpactParameter(
            impactParameterRg = 5.4,
            r0Rg = 30.0,
            stepPhi = 0.005,
            maxSteps = 20_000
        )
        val fine = SchwarzschildRayTracer.traceInwardByImpactParameter(
            impactParameterRg = 5.4,
            r0Rg = 30.0,
            stepPhi = 0.001,
            maxSteps = 80_000
        )

        assertEquals(RayOutcome.ESCAPED, coarse.outcome)
        assertEquals(RayOutcome.ESCAPED, medium.outcome)
        assertEquals(RayOutcome.ESCAPED, fine.outcome)

        val errCoarse = abs(coarse.minRadiusRg - fine.minRadiusRg)
        val errMedium = abs(medium.minRadiusRg - fine.minRadiusRg)
        assertTrue(
            "Expected finer step error ($errMedium) <= coarse step error ($errCoarse)",
            errMedium <= errCoarse + 1e-9
        )
        assertTrue(
            "Medium-to-fine minRadius should agree tightly (< 1e-4 rg), got $errMedium",
            errMedium < 1e-4
        )
    }

    @Test
    fun radialShots_inwardAndOutward_areHandledWithoutDivisionByZero() {
        val inward = SchwarzschildRayTracer.traceFromLocalAngle(alphaDeg = 180.0, r0Rg = 30.0)
        val outward = SchwarzschildRayTracer.traceFromLocalAngle(alphaDeg = 0.0, r0Rg = 30.0)

        assertEquals(RayOutcome.CAPTURED, inward.outcome)
        assertEquals(RayOutcome.ESCAPED, outward.outcome)
        assertEquals(0.0, inward.impactParameterRg, 1e-12)
        assertEquals(0.0, outward.impactParameterRg, 1e-12)
        assertTrue(inward.points.all { it.xRg.isFinite() && abs(it.yRg) < 1e-12 })
        assertTrue(outward.points.all { it.xRg.isFinite() && abs(it.yRg) < 1e-12 })
        assertEquals(2.0, inward.points.last().xRg, 1e-9)
        assertTrue(outward.points.last().xRg > 30.0)
    }

    @Test
    fun symmetricAngles_produceMirroredPaths() {
        val pos = SchwarzschildRayTracer.traceFromLocalAngle(alphaDeg = 165.0, r0Rg = 30.0)
        val neg = SchwarzschildRayTracer.traceFromLocalAngle(alphaDeg = -165.0, r0Rg = 30.0)

        assertEquals(pos.outcome, neg.outcome)
        assertEquals(pos.minRadiusRg, neg.minRadiusRg, 1e-9)
        assertEquals(pos.points.last().xRg, neg.points.last().xRg, 1e-6)
        assertEquals(-pos.points.last().yRg, neg.points.last().yRg, 1e-6)
    }

    @Test
    fun insufficientStepBudget_reportsTraceLimitReachedSeparately() {
        val limited = SchwarzschildRayTracer.traceInwardByImpactParameter(
            impactParameterRg = 5.4,
            r0Rg = 30.0,
            stepPhi = 0.002,
            maxSteps = 40
        )

        assertEquals(RayOutcome.TRACE_LIMIT_REACHED, limited.outcome)
        val lastR = hypot(limited.points.last().xRg, limited.points.last().yRg)
        assertTrue(lastR > 2.0 && lastR < 55.0)
    }
}
