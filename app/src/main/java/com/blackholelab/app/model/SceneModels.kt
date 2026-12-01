package com.blackholelab.app.model

import com.blackholelab.app.physics.KerrPhysics
import kotlin.math.abs

enum class AppDestination {
    EXPLORE,
    PLAYGROUND,
    LEARN
}

enum class RenderQuality(val scaleFactor: Float, val maxSteps: Int) {
    AUTO(0.85f, 68),
    LOW(0.60f, 48),
    MEDIUM(0.80f, 64),
    HIGH(1.00f, 96)
}

enum class ActiveSliderControl {
    SPIN,
    TEMPERATURE,
    MASS,
    OUTER_RADIUS,
    THICKNESS,
    DENSITY,
    ROTATION_SPEED
}

data class BlackHolePhysicsParams(
    val massSolar: Double = 10.0,
    val spin: Double = 0.0,
    val physicsLinkedInnerEdge: Boolean = true
)

data class DiskParams(
    val outerRadiusRg: Double = 18.0,
    val temperatureK: Double = 6500.0,
    val thickness: Float = 0.42f,
    val relativeDensity: Float = 1.0f,
    val rotationSpeed: Float = 1.0f
)

data class CameraState(
    val yawRad: Float = 0.35f,
    val pitchRad: Float = 0.24f,
    val distanceRg: Float = 26.0f
) {
    companion object {
        val DEFAULT = CameraState(yawRad = 0.35f, pitchRad = 0.24f, distanceRg = 26.0f)
        const val MIN_PITCH_RAD = -1.48f // ~ -85 deg (near face-on from below)
        const val MAX_PITCH_RAD = 1.48f  // ~ +85 deg (near face-on from above)
        const val MIN_DISTANCE_RG = 11.0f
        const val MAX_DISTANCE_RG = 55.0f
    }
}

data class AppearanceParams(
    val lensingStrength: Float = 1.0f,
    val brightnessAsymmetry: Float = 0.65f,
    val bloom: Float = 0.35f,
    val exposure: Float = 1.05f,
    val quality: RenderQuality = RenderQuality.AUTO,
    val reducedMotion: Boolean = false
)

data class SceneState(
    val physics: BlackHolePhysicsParams = BlackHolePhysicsParams(),
    val disk: DiskParams = DiskParams(),
    val camera: CameraState = CameraState.DEFAULT,
    val appearance: AppearanceParams = AppearanceParams(),
    val seed: Float = 42.0f,
    val isPaused: Boolean = false
) {
    fun computeKerrRadii(): KerrPhysics.KerrRadii =
        KerrPhysics.computeRadii(physics.spin, physics.massSolar)

    fun effectiveInnerRadiusRg(): Double {
        val radii = computeKerrRadii()
        return if (physics.physicsLinkedInnerEdge) radii.iscoRg else 6.0
    }

    fun effectiveOuterRadiusRg(): Double {
        return KerrPhysics.clampOuterDiskRadiusRg(disk.outerRadiusRg, effectiveInnerRadiusRg())
    }
}

/**
 * Immutable snapshot captured when the user taps Pin for Before/After comparison.
 * Includes exact parameters, camera pose, procedural seed, and frozen animation time.
 */
data class PinSnapshot(
    val scene: SceneState,
    val animationTimeSec: Float
)

data class CompareState(
    val isActive: Boolean = false,
    val snapshot: PinSnapshot? = null,
    val dividerFraction: Float = 0.5f
)

/**
 * Builds a concise human-readable summary of what changed between the pinned snapshot and current scene.
 */
fun formatCompareChangeSummary(pinned: SceneState, current: SceneState): String? {
    val changes = mutableListOf<String>()

    if (abs(pinned.physics.spin - current.physics.spin) >= 0.005) {
        changes += "Spin %+.2f → %+.2f".format(pinned.physics.spin, current.physics.spin)
    }
    if (abs(pinned.disk.temperatureK - current.disk.temperatureK) >= 50.0) {
        changes += "Temp %,d K → %,d K".format(
            pinned.disk.temperatureK.toInt(),
            current.disk.temperatureK.toInt()
        )
    }
    if (abs(pinned.disk.outerRadiusRg - current.disk.outerRadiusRg) >= 0.2) {
        changes += "Outer %.1f → %.1f rg".format(
            pinned.effectiveOuterRadiusRg(),
            current.effectiveOuterRadiusRg()
        )
    }
    if (abs(pinned.disk.thickness - current.disk.thickness) >= 0.02f) {
        changes += "Thickness %.2f → %.2f".format(pinned.disk.thickness, current.disk.thickness)
    }
    if (abs(pinned.disk.relativeDensity - current.disk.relativeDensity) >= 0.03f) {
        changes += "Density %.2f → %.2f".format(pinned.disk.relativeDensity, current.disk.relativeDensity)
    }
    if (abs(pinned.appearance.lensingStrength - current.appearance.lensingStrength) >= 0.03f) {
        changes += "Lensing %.2f → %.2f".format(
            pinned.appearance.lensingStrength,
            current.appearance.lensingStrength
        )
    }
    if (abs(pinned.appearance.brightnessAsymmetry - current.appearance.brightnessAsymmetry) >= 0.03f) {
        changes += "Asymmetry %.2f → %.2f".format(
            pinned.appearance.brightnessAsymmetry,
            current.appearance.brightnessAsymmetry
        )
    }
    if (abs(pinned.appearance.bloom - current.appearance.bloom) >= 0.03f) {
        changes += "Glow %.2f → %.2f".format(pinned.appearance.bloom, current.appearance.bloom)
    }
    if (abs(pinned.appearance.exposure - current.appearance.exposure) >= 0.03f) {
        changes += "Exposure %.2f → %.2f".format(pinned.appearance.exposure, current.appearance.exposure)
    }
    if (pinned.physics.physicsLinkedInnerEdge != current.physics.physicsLinkedInnerEdge) {
        changes += if (current.physics.physicsLinkedInnerEdge) "ISCO link On" else "ISCO link Off"
    }

    return if (changes.isEmpty()) null else changes.take(2).joinToString(" · ")
}
