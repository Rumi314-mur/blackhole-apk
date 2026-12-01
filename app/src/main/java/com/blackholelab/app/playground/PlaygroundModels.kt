package com.blackholelab.app.playground

import com.blackholelab.app.physics.SchwarzschildRayTracer
import com.blackholelab.app.physics.SchwarzschildRayTracer.PhotonTraceResult
import com.blackholelab.app.physics.SchwarzschildRayTracer.RayOutcome
import kotlin.math.abs

data class SampleShot(
    val id: String,
    val label: String,
    val angleDeg: Double
)

data class GuidedExperimentStatus(
    val completed: Boolean = false,
    val shotA: PhotonTraceResult? = null,
    val shotB: PhotonTraceResult? = null,
    val angleGapDeg: Double? = null
)

data class PlaygroundUiState(
    val emitterR0Rg: Double = SchwarzschildRayTracer.DEFAULT_EMITTER_R0_RG,
    val aimAngleDeg: Double = 169.5,
    val aimArrowLengthFraction: Float = 0.65f,
    val isAiming: Boolean = false,
    val isComputing: Boolean = false,
    /**
     * Bounded list of traced paths (newest at index 0).
     * At least the last two paths are kept and drawn with distinct color and line pattern.
     */
    val traces: List<PhotonTraceResult> = emptyList(),
    /**
     * Playback progress [0f..1f] for the newest trace (used for live animation and Replay).
     */
    val latestTraceProgress: Float = 1f,
    val guidedExperiment: GuidedExperimentStatus = GuidedExperimentStatus(),
    val noticeDismissed: Boolean = false
) {
    val latestTrace: PhotonTraceResult? get() = traces.getOrNull(0)
    val previousTrace: PhotonTraceResult? get() = traces.getOrNull(1)
}

object PlaygroundSampleShots {
    // At r0 = 30 rg, critical capture angle is ~170.367 deg (b_c = 3*sqrt(3) ~ 5.196 rg).
    val ALL: List<SampleShot> = listOf(
        SampleShot(
            id = "grazing_escape",
            label = "Grazing Escape (b = 5.4 rg)",
            angleDeg = SchwarzschildRayTracer.inwardAngleDegFromImpactParameter(30.0, 5.4)
        ),
        SampleShot(
            id = "grazing_capture",
            label = "Grazing Capture (b = 5.0 rg)",
            angleDeg = SchwarzschildRayTracer.inwardAngleDegFromImpactParameter(30.0, 5.0)
        ),
        SampleShot(
            id = "strong_bend",
            label = "Strong Bend (b = 7.5 rg)",
            angleDeg = SchwarzschildRayTracer.inwardAngleDegFromImpactParameter(30.0, 7.5)
        ),
        SampleShot(
            id = "radial_in",
            label = "Radial In (180°)",
            angleDeg = 180.0
        )
    )
}

/**
 * Checks whether the last two shots (or any pair of nearby shots within 3.0 deg)
 * found one escaping ray and one captured ray for the Section 1 guided experiment.
 */
fun evaluateGuidedExperiment(traces: List<PhotonTraceResult>): GuidedExperimentStatus {
    if (traces.size < 2) {
        return GuidedExperimentStatus(
            completed = false,
            shotA = traces.getOrNull(0),
            shotB = null,
            angleGapDeg = null
        )
    }

    val latest = traces[0]
    val prev = traces[1]
    val gapLatestTwo = angularDifferenceDeg(latest.launchAngleDeg, prev.launchAngleDeg)
    val oppositeLatestTwo =
        (latest.outcome == RayOutcome.CAPTURED && prev.outcome == RayOutcome.ESCAPED) ||
            (latest.outcome == RayOutcome.ESCAPED && prev.outcome == RayOutcome.CAPTURED)

    if (oppositeLatestTwo && gapLatestTwo <= 3.0) {
        return GuidedExperimentStatus(
            completed = true,
            shotA = prev,
            shotB = latest,
            angleGapDeg = gapLatestTwo
        )
    }

    return GuidedExperimentStatus(
        completed = false,
        shotA = prev,
        shotB = latest,
        angleGapDeg = gapLatestTwo
    )
}

private fun angularDifferenceDeg(a: Double, b: Double): Double {
    val diff = abs(SchwarzschildRayTracer.normalizeAngleDeg(a - b))
    return if (diff > 180.0) 360.0 - diff else diff
}
