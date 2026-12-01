package com.blackholelab.app.physics

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Pure JVM analytical Kerr black hole geometry in gravitational-radius units (rg = GM / c^2).
 *
 * Signed spin convention (matching Leo C. Stein's Kerr Calculator V2 and Bardeen-Press-Teukolsky 1972):
 * - The accretion disk orbits counter-clockwise when viewed from +Y.
 * - Positive spin (a* > 0) is prograde (black hole spin aligned with the disk's angular momentum).
 * - Negative spin (a* < 0) is retrograde (black hole spin opposed to the disk's angular momentum).
 * - Valid dimensionless spin range: [-0.998, +0.998].
 */
object KerrPhysics {

    /**
     * Nominal solar gravitational radius: GM_sun / c^2 in kilometres (IAU 2015 / CODATA).
     */
    const val SOLAR_RG_KM: Double = 1.476625038050125

    const val MIN_SPIN: Double = -0.998
    const val MAX_SPIN: Double = 0.998

    const val MIN_MASS_SOLAR: Double = 3.0
    const val MAX_MASS_SOLAR: Double = 1.0e10

    data class KerrRadii(
        val clampedSpin: Double,
        val massSolar: Double,
        val rgKm: Double,
        val eventHorizonRg: Double,
        val photonOrbitRg: Double,
        val iscoRg: Double,
        val eventHorizonKm: Double,
        val photonOrbitKm: Double,
        val iscoKm: Double
    )

    fun clampSpin(spin: Double): Double = spin.coerceIn(MIN_SPIN, MAX_SPIN)

    /**
     * Gravitational radius rg = GM / c^2 in kilometres for a mass expressed in solar masses.
     */
    fun gravitationalRadiusKm(massSolar: Double): Double {
        val safeMass = massSolar.coerceAtLeast(1e-6)
        return safeMass * SOLAR_RG_KM
    }

    /**
     * Outer event horizon Boyer-Lindquist coordinate radius in rg units:
     * r_h / rg = 1 + sqrt(1 - a*^2)
     */
    fun outerEventHorizonRg(spin: Double): Double {
        val a = clampSpin(spin)
        return 1.0 + sqrt((1.0 - a * a).coerceAtLeast(0.0))
    }

    /**
     * Equatorial circular photon orbit in the chosen disk direction (in rg units):
     * r_ph / rg = 2 * (1 + cos((2/3) * arccos(-a*)))
     *
     * At a* = 0:     r_ph = 3.0 rg
     * As a* -> +1:   r_ph -> 1.0 rg (prograde)
     * As a* -> -1:   r_ph -> 4.0 rg (retrograde)
     */
    fun equatorialPhotonOrbitRg(spin: Double): Double {
        val a = clampSpin(spin)
        val arg = (-a).coerceIn(-1.0, 1.0)
        return 2.0 * (1.0 + cos((2.0 / 3.0) * acos(arg)))
    }

    /**
     * Equatorial Innermost Stable Circular Orbit (ISCO) in the chosen disk direction (in rg units),
     * using the Bardeen, Press & Teukolsky (1972) analytical formula:
     *   Z1 = 1 + (1 - a*^2)^(1/3) * ((1 + |a*|)^(1/3) + (1 - |a*|)^(1/3))
     *   Z2 = sqrt(3 * a*^2 + Z1^2)
     *   r_ISCO / rg = 3 + Z2 - sgn(a*) * sqrt((3 - Z1) * (3 + Z1 + 2 * Z2))
     *
     * Verified checkpoints:
     * - a* =  0.0 -> 6.000 rg
     * - a* = +0.5 -> ~4.233 rg (prograde)
     * - a* = -0.5 -> ~7.555 rg (retrograde)
     */
    fun equatorialIscoRg(spin: Double): Double {
        val a = clampSpin(spin)
        val absA = abs(a)
        val oneMinusA2 = (1.0 - absA * absA).coerceAtLeast(0.0)
        val z1 = 1.0 + cbrt(oneMinusA2) * (cbrt(1.0 + absA) + cbrt((1.0 - absA).coerceAtLeast(0.0)))
        val z2 = sqrt(3.0 * absA * absA + z1 * z1)
        val radTerm = sqrt(((3.0 - z1) * (3.0 + z1 + 2.0 * z2)).coerceAtLeast(0.0))
        return when {
            a > 0.0 -> 3.0 + z2 - radTerm
            a < 0.0 -> 3.0 + z2 + radTerm
            else -> 3.0 + z2 - sign(a) * radTerm // 6.0 exactly at a = 0
        }
    }

    /**
     * Compute all analytical Kerr radii in both rg and kilometres for the given spin and mass.
     */
    fun computeRadii(spin: Double, massSolar: Double): KerrRadii {
        val a = clampSpin(spin)
        val rgKm = gravitationalRadiusKm(massSolar)
        val rh = outerEventHorizonRg(a)
        val rph = equatorialPhotonOrbitRg(a)
        val risco = equatorialIscoRg(a)
        return KerrRadii(
            clampedSpin = a,
            massSolar = massSolar.coerceAtLeast(1e-6),
            rgKm = rgKm,
            eventHorizonRg = rh,
            photonOrbitRg = rph,
            iscoRg = risco,
            eventHorizonKm = rh * rgKm,
            photonOrbitKm = rph * rgKm,
            iscoKm = risco * rgKm
        )
    }

    /**
     * Ensure outer disk radius always stays strictly greater than the inner disk edge for every spin.
     */
    fun clampOuterDiskRadiusRg(outerRg: Double, innerRg: Double, maxOuterRg: Double = 36.0): Double {
        val minAllowed = innerRg + 2.0
        return outerRg.coerceIn(minAllowed, maxOuterRg.coerceAtLeast(minAllowed))
    }
}
