package com.blackholelab.app.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests for analytical Kerr radii (Master Prompt Section 6, Test 1).
 *
 * Verifies:
 * 1. Zero spin gives r_h = 2 rg, r_ph = 3 rg, and r_ISCO = 6 rg.
 * 2. Signed spin +0.5 gives disk-direction ISCO ~ 4.233 rg (prograde).
 * 3. Signed spin -0.5 gives disk-direction ISCO ~ 7.555 rg (retrograde).
 * 4. Both prograde and retrograde branches behave monotonically and produce finite, ordered
 *    outputs at the permitted spin limits (-0.998 and +0.998).
 * 5. Physical kilometre scaling updates proportionally with solar mass.
 */
class KerrPhysicsTest {

    @Test
    fun zeroSpin_givesExactSchwarzschildRadii() {
        val radii = KerrPhysics.computeRadii(spin = 0.0, massSolar = 10.0)

        assertEquals(2.0, radii.eventHorizonRg, 1e-9)
        assertEquals(3.0, radii.photonOrbitRg, 1e-9)
        assertEquals(6.0, radii.iscoRg, 1e-9)
    }

    @Test
    fun positiveHalfSpin_givesProgradeIscoApprox4233() {
        val isco = KerrPhysics.equatorialIscoRg(0.5)
        assertEquals(4.2330025, isco, 1e-3)
        // Prograde photon orbit is also strictly smaller than 3 rg
        val rph = KerrPhysics.equatorialPhotonOrbitRg(0.5)
        assertTrue("Prograde r_ph should be < 3 rg, was $rph", rph < 3.0 && rph > 2.0)
    }

    @Test
    fun negativeHalfSpin_givesRetrogradeIscoApprox7555() {
        val isco = KerrPhysics.equatorialIscoRg(-0.5)
        assertEquals(7.5545847, isco, 1e-3)
        // Retrograde photon orbit is strictly larger than 3 rg
        val rph = KerrPhysics.equatorialPhotonOrbitRg(-0.5)
        assertTrue("Retrograde r_ph should be > 3 rg, was $rph", rph > 3.0 && rph < 4.0)
    }

    @Test
    fun bothBranches_areFiniteAndProperlyOrderedAtLimits() {
        val progradeMax = KerrPhysics.computeRadii(spin = KerrPhysics.MAX_SPIN, massSolar = 10.0)
        val retrogradeMax = KerrPhysics.computeRadii(spin = KerrPhysics.MIN_SPIN, massSolar = 10.0)

        for (r in listOf(progradeMax, retrogradeMax)) {
            assertTrue(r.eventHorizonRg.isFinite())
            assertTrue(r.photonOrbitRg.isFinite())
            assertTrue(r.iscoRg.isFinite())
            assertTrue(r.eventHorizonKm.isFinite())
            assertTrue(r.photonOrbitKm.isFinite())
            assertTrue(r.iscoKm.isFinite())
            assertTrue(
                "Expected 1 < r_h < r_ph < r_ISCO for spin=${r.clampedSpin}, got " +
                    "rh=${r.eventHorizonRg}, rph=${r.photonOrbitRg}, isco=${r.iscoRg}",
                r.eventHorizonRg > 1.0 &&
                    r.eventHorizonRg < r.photonOrbitRg &&
                    r.photonOrbitRg < r.iscoRg
            )
        }

        // Prograde extreme approaches 1 rg; retrograde extreme approaches 9 rg
        assertTrue(progradeMax.iscoRg < 1.3)
        assertTrue(retrogradeMax.iscoRg > 8.9 && retrogradeMax.iscoRg < 9.0)
    }

    @Test
    fun outOfRangeSpin_isClampedSafely() {
        val high = KerrPhysics.computeRadii(spin = 1.5, massSolar = 10.0)
        val low = KerrPhysics.computeRadii(spin = -2.0, massSolar = 10.0)

        assertEquals(KerrPhysics.MAX_SPIN, high.clampedSpin, 1e-12)
        assertEquals(KerrPhysics.MIN_SPIN, low.clampedSpin, 1e-12)
        assertTrue(high.iscoRg.isFinite() && low.iscoRg.isFinite())
    }

    @Test
    fun massChange_scalesKilometreReadoutsLinearly() {
        val tenSolar = KerrPhysics.computeRadii(spin = 0.0, massSolar = 10.0)
        val millionSolar = KerrPhysics.computeRadii(spin = 0.0, massSolar = 1_000_000.0)

        // Dimensionless radii stay identical
        assertEquals(tenSolar.iscoRg, millionSolar.iscoRg, 1e-12)
        // Physical kilometre scale increases by 100,000x
        assertEquals(tenSolar.iscoKm * 100_000.0, millionSolar.iscoKm, 1e-3)
    }

    @Test
    fun outerDiskRadius_alwaysExceedsInnerEdgeForAllSpins() {
        val testSpins = listOf(-0.998, -0.5, 0.0, 0.5, 0.998)
        for (spin in testSpins) {
            val isco = KerrPhysics.equatorialIscoRg(spin)
            val clampedOuter = KerrPhysics.clampOuterDiskRadiusRg(outerRg = 5.0, innerRg = isco)
            assertTrue(
                "Outer radius ($clampedOuter) must exceed ISCO ($isco) at spin=$spin",
                clampedOuter > isco
            )
        }
    }
}
