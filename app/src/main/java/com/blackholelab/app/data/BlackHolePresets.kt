package com.blackholelab.app.data

import com.blackholelab.app.model.AppearanceParams
import com.blackholelab.app.model.BlackHolePhysicsParams
import com.blackholelab.app.model.CameraState
import com.blackholelab.app.model.DiskParams
import com.blackholelab.app.model.SceneState

/**
 * Offline presets shipped in v1.0 (Master Prompt Section 5).
 * Each preset defines spin, mass, disk parameters, camera pose, and procedural seed.
 */
data class BlackHolePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val scene: SceneState
)

enum class GuidedLessonId {
    MOVE_INNER_EDGE,
    CATCH_OR_ESCAPE
}

object BlackHolePresets {
    const val ID_NON_SPINNING = "non_spinning_ref"
    const val ID_POSITIVE_SPIN = "positive_spin_disk"
    const val ID_RETROGRADE = "retrograde_disk"

    val NON_SPINNING_REFERENCE = BlackHolePreset(
        id = ID_NON_SPINNING,
        title = "Non-Spinning Reference",
        subtitle = "Schwarzschild baseline (a* = 0.00, ISCO = 6.00 rg, 10 M☉)",
        scene = SceneState(
            physics = BlackHolePhysicsParams(
                massSolar = 10.0,
                spin = 0.0,
                physicsLinkedInnerEdge = true
            ),
            disk = DiskParams(
                outerRadiusRg = 18.0,
                temperatureK = 6500.0,
                thickness = 0.42f,
                relativeDensity = 1.0f,
                rotationSpeed = 1.0f
            ),
            camera = CameraState(yawRad = 0.35f, pitchRad = 0.24f, distanceRg = 26.0f),
            appearance = AppearanceParams(),
            seed = 42.0f,
            isPaused = false
        )
    )

    val POSITIVE_SPIN_DISK = BlackHolePreset(
        id = ID_POSITIVE_SPIN,
        title = "Positive-Spin Disk",
        subtitle = "Prograde spin (a* = +0.90, ISCO ≈ 2.32 rg) with a tighter, hotter inner edge",
        scene = SceneState(
            physics = BlackHolePhysicsParams(
                massSolar = 10.0,
                spin = 0.90,
                physicsLinkedInnerEdge = true
            ),
            disk = DiskParams(
                outerRadiusRg = 16.0,
                temperatureK = 9500.0,
                thickness = 0.36f,
                relativeDensity = 1.15f,
                rotationSpeed = 1.35f
            ),
            camera = CameraState(yawRad = 0.55f, pitchRad = 0.28f, distanceRg = 22.0f),
            appearance = AppearanceParams(),
            seed = 108.0f,
            isPaused = false
        )
    )

    val RETROGRADE_DISK = BlackHolePreset(
        id = ID_RETROGRADE,
        title = "Retrograde Disk",
        subtitle = "Opposed spin (a* = −0.90, ISCO ≈ 8.72 rg) pushing the inner edge outward",
        scene = SceneState(
            physics = BlackHolePhysicsParams(
                massSolar = 10.0,
                spin = -0.90,
                physicsLinkedInnerEdge = true
            ),
            disk = DiskParams(
                outerRadiusRg = 24.0,
                temperatureK = 4800.0,
                thickness = 0.48f,
                relativeDensity = 0.95f,
                rotationSpeed = 0.85f
            ),
            camera = CameraState(yawRad = -0.25f, pitchRad = 0.26f, distanceRg = 30.0f),
            appearance = AppearanceParams(),
            seed = 217.0f,
            isPaused = false
        )
    )

    val ALL: List<BlackHolePreset> = listOf(
        NON_SPINNING_REFERENCE,
        POSITIVE_SPIN_DISK,
        RETROGRADE_DISK
    )

    fun findById(id: String?): BlackHolePreset? = ALL.firstOrNull { it.id == id }
}
