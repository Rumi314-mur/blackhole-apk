package com.blackholelab.app.playground

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.blackholelab.app.R
import com.blackholelab.app.physics.SchwarzschildRayTracer
import com.blackholelab.app.physics.SchwarzschildRayTracer.PhotonTraceResult
import com.blackholelab.app.physics.SchwarzschildRayTracer.RayOutcome
import com.blackholelab.app.ui.Formatters
import com.blackholelab.app.ui.theme.CyanAccent
import com.blackholelab.app.ui.theme.CyanContainer
import com.blackholelab.app.ui.theme.DeepSurface
import com.blackholelab.app.ui.theme.ElevatedSurface
import com.blackholelab.app.ui.theme.GlassSurface
import com.blackholelab.app.ui.theme.MutedSlate
import com.blackholelab.app.ui.theme.SoftWhite
import com.blackholelab.app.ui.theme.SpaceBlack
import com.blackholelab.app.ui.theme.SubtleBorder
import com.blackholelab.app.ui.theme.WarmAmber
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val CapturedRed = Color(0xFFFF6B6B)
private val EscapedGreen = Color(0xFF4ADE80)

/**
 * Top-down 2D Schwarzschild Photon Playground (Stage 2 / Milestone 3).
 *
 * - Always uses Schwarzschild (non-spinning) geometry and informs the viewer on entry.
 * - Preserves the main Explore scene's settings untouched when switching back.
 * - Dragging aims a local launch arrow from the emitter at r0 = 30 rg; releasing traces the ray.
 * - Keeps at least the last two paths with distinct colors AND line patterns (solid vs dashed).
 */
@Composable
fun PhotonPlaygroundScreen(
    exploreSpin: Double,
    playgroundViewModel: PlaygroundViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val state by playgroundViewModel.uiState.collectAsState()
    val currentB = SchwarzschildRayTracer.impactParameterFromAngleDeg(state.emitterR0Rg, state.aimAngleDeg)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SpaceBlack)
            .statusBarsPadding()
    ) {
        // Schwarzschild geometry notice banner
        if (!state.noticeDismissed) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = CyanContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val noticeText = if (abs(exploreSpin) >= 0.005) {
                        stringResource(
                            R.string.playground_schwarzschild_notice_spin,
                            Formatters.formatSpin(exploreSpin)
                        )
                    } else {
                        stringResource(R.string.playground_schwarzschild_notice)
                    }
                    Text(
                        text = noticeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftWhite,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = playgroundViewModel::dismissNotice) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MutedSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Guided experiment card (Section 1)
        GuidedExperimentCard(
            status = state.guidedExperiment,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )

        // Interactive 2D top-down Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            PhotonLabCanvas(
                state = state,
                onAimDrag = { angleDeg, lengthFraction ->
                    playgroundViewModel.setAim(angleDeg, lengthFraction, aiming = true)
                },
                onAimRelease = {
                    playgroundViewModel.launchCurrentAim()
                },
                modifier = Modifier.fillMaxSize()
            )

            // Compact legend in top-left of canvas
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(10.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        text = stringResource(R.string.playground_legend_latest),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                    Text(
                        text = stringResource(R.string.playground_legend_previous),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmAmber
                    )
                    Text(
                        text = stringResource(R.string.playground_drag_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            }
        }

        // Bottom control panel
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(18.dp),
            color = DeepSurface,
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Angle & impact parameter readout + Launch button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "α = %.1f°   ·   b = %.2f rg",
                                state.aimAngleDeg,
                                currentB
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = SoftWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.playground_critical_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                    Button(
                        onClick = playgroundViewModel::launchCurrentAim,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = SpaceBlack
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.playground_action_launch),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Single-step angle adjustment + Replay + Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AngleStepButton("−1°") { playgroundViewModel.stepAngle(-1.0, autoLaunch = true) }
                    AngleStepButton("−0.1°") { playgroundViewModel.stepAngle(-0.1, autoLaunch = true) }
                    AngleStepButton("+0.1°") { playgroundViewModel.stepAngle(0.1, autoLaunch = true) }
                    AngleStepButton("+1°") { playgroundViewModel.stepAngle(1.0, autoLaunch = true) }

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = playgroundViewModel::replayLatest,
                        enabled = state.traces.isNotEmpty(),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = stringResource(R.string.playground_action_replay),
                            tint = if (state.traces.isNotEmpty()) CyanAccent else MutedSlate
                        )
                    }
                    IconButton(
                        onClick = playgroundViewModel::clearTraces,
                        enabled = state.traces.isNotEmpty(),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.playground_action_clear),
                            tint = if (state.traces.isNotEmpty()) SoftWhite else MutedSlate
                        )
                    }
                }

                // Sample shots horizontal strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlaygroundSampleShots.ALL.forEach { sample ->
                        AssistChip(
                            onClick = { playgroundViewModel.launchSampleShot(sample) },
                            label = {
                                Text(
                                    text = sample.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftWhite
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = ElevatedSurface
                            ),
                            border = BorderStroke(1.dp, SubtleBorder)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AngleStepButton(
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, SubtleBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftWhite),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = Modifier.height(40.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun GuidedExperimentCard(
    status: GuidedExperimentStatus,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = DeepSurface,
        border = BorderStroke(
            1.dp,
            if (status.completed) EscapedGreen.copy(alpha = 0.7f) else SubtleBorder
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (status.completed) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EscapedGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.playground_experiment_prompt),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (status.completed) EscapedGreen else SoftWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (status.shotA != null || status.shotB != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    status.shotA?.let { shot ->
                        ShotOutcomePill(
                            prefix = "Shot 1",
                            trace = shot,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    status.shotB?.let { shot ->
                        ShotOutcomePill(
                            prefix = "Shot 2",
                            trace = shot,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (status.completed && status.angleGapDeg != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.playground_experiment_success,
                            String.format(Locale.US, "%.2f", status.angleGapDeg)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = EscapedGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun ShotOutcomePill(
    prefix: String,
    trace: PhotonTraceResult,
    modifier: Modifier = Modifier
) {
    val outcomeLabel = when (trace.outcome) {
        RayOutcome.CAPTURED -> stringResource(R.string.outcome_captured)
        RayOutcome.ESCAPED -> stringResource(R.string.outcome_escaped)
        RayOutcome.TRACE_LIMIT_REACHED -> stringResource(R.string.outcome_trace_limit)
    }
    val outcomeColor = when (trace.outcome) {
        RayOutcome.CAPTURED -> CapturedRed
        RayOutcome.ESCAPED -> EscapedGreen
        RayOutcome.TRACE_LIMIT_REACHED -> WarmAmber
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = ElevatedSurface
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(
                text = "$prefix: ${String.format(Locale.US, "%.1f°", trace.launchAngleDeg)} (b=${String.format(Locale.US, "%.2f", trace.impactParameterRg)})",
                style = MaterialTheme.typography.labelSmall,
                color = SoftWhite,
                maxLines = 1
            )
            Text(
                text = outcomeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = outcomeColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PhotonLabCanvas(
    state: PlaygroundUiState,
    onAimDrag: (Double, Float) -> Unit,
    onAimRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnAimDrag by rememberUpdatedState(onAimDrag)
    val latestOnAimRelease by rememberUpdatedState(onAimRelease)
    val emitterR0 = state.emitterR0Rg

    Canvas(
        modifier = modifier
            .pointerInput(emitterR0) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val (bhCenter, scale) = computeViewportTransform(size.width.toFloat(), size.height.toFloat(), emitterR0)
                        val emitterPx = Offset(bhCenter.x + (emitterR0 * scale).toFloat(), bhCenter.y)
                        val dx = (startOffset.x - emitterPx.x).toDouble()
                        val dy = -(startOffset.y - emitterPx.y).toDouble() // screen +Y is down; world +Y is up
                        SchwarzschildRayTracer.angleDegFromWorldVector(dx, dy)?.let { angle ->
                            val lenFrac = (hypot(dx, dy) / (12.0 * scale)).toFloat().coerceIn(0.3f, 1.0f)
                            latestOnAimDrag(angle, lenFrac)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val (bhCenter, scale) = computeViewportTransform(size.width.toFloat(), size.height.toFloat(), emitterR0)
                        val emitterPx = Offset(bhCenter.x + (emitterR0 * scale).toFloat(), bhCenter.y)
                        val pos = change.position
                        val dx = (pos.x - emitterPx.x).toDouble()
                        val dy = -(pos.y - emitterPx.y).toDouble()
                        SchwarzschildRayTracer.angleDegFromWorldVector(dx, dy)?.let { angle ->
                            val lenFrac = (hypot(dx, dy) / (12.0 * scale)).toFloat().coerceIn(0.3f, 1.0f)
                            latestOnAimDrag(angle, lenFrac)
                        }
                    },
                    onDragEnd = {
                        latestOnAimRelease()
                    }
                )
            }
    ) {
        val (bhCenter, scale) = computeViewportTransform(size.width, size.height, emitterR0)

        fun toScreen(xRg: Double, yRg: Double): Offset = Offset(
            x = bhCenter.x + (xRg * scale).toFloat(),
            y = bhCenter.y - (yRg * scale).toFloat()
        )

        // Subtle radial reference grid (10, 20, 30 rg)
        listOf(10.0, 20.0, 30.0).forEach { r ->
            drawCircle(
                color = Color(0x1EFFFFFF),
                radius = (r * scale).toFloat(),
                center = bhCenter,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Photon sphere (r = 3 rg) dashed cyan ring
        drawCircle(
            color = CyanAccent.copy(alpha = 0.55f),
            radius = (SchwarzschildRayTracer.PHOTON_SPHERE_RG * scale).toFloat(),
            center = bhCenter,
            style = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        )

        // Event horizon (r = 2 rg) solid black circle with subtle rim
        val horizonRadiusPx = (SchwarzschildRayTracer.HORIZON_RG * scale).toFloat().coerceAtLeast(10f)
        drawCircle(
            color = Color.Black,
            radius = horizonRadiusPx,
            center = bhCenter
        )
        drawCircle(
            color = Color(0xAA94A3B8),
            radius = horizonRadiusPx,
            center = bhCenter,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Draw older traces first, then previous (dashed amber), then latest (solid cyan)
        val traces = state.traces
        for (idx in traces.indices.reversed()) {
            val trace = traces[idx]
            val points = trace.points
            if (points.size < 2) continue

            val progress = if (idx == 0) state.latestTraceProgress.coerceIn(0f, 1f) else 1f
            val drawCount = ((points.size - 1) * progress).roundToInt().coerceAtLeast(1)

            val path = Path()
            val first = toScreen(points[0].xRg, points[0].yRg)
            path.moveTo(first.x, first.y)
            for (i in 1..min(drawCount, points.lastIndex)) {
                val p = toScreen(points[i].xRg, points[i].yRg)
                path.lineTo(p.x, p.y)
            }

            val strokeColor: Color
            val strokeStyle: Stroke
            when (idx) {
                0 -> {
                    strokeColor = CyanAccent
                    strokeStyle = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                }
                1 -> {
                    strokeColor = WarmAmber
                    strokeStyle = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                    )
                }
                else -> {
                    strokeColor = MutedSlate.copy(alpha = 0.45f)
                    strokeStyle = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f)
                    )
                }
            }

            drawPath(path = path, color = strokeColor, style = strokeStyle)

            // Animated photon head on the newest trace
            if (idx == 0) {
                val headPt = points[min(drawCount, points.lastIndex)]
                val headPx = toScreen(headPt.xRg, headPt.yRg)
                drawCircle(
                    color = CyanAccent.copy(alpha = 0.35f),
                    radius = 10.dp.toPx(),
                    center = headPx
                )
                drawCircle(
                    color = SoftWhite,
                    radius = 4.dp.toPx(),
                    center = headPx
                )
            }
        }

        // Marked emitter at (r0, 0)
        val emitterPx = toScreen(emitterR0, 0.0)
        drawCircle(
            color = CyanAccent.copy(alpha = 0.28f),
            radius = 13.dp.toPx(),
            center = emitterPx
        )
        drawCircle(
            color = CyanAccent,
            radius = 5.5.dp.toPx(),
            center = emitterPx
        )

        // Aiming arrow from emitter (length aids aiming only; never alters speed of light)
        val angleRad = Math.toRadians(state.aimAngleDeg)
        val arrowLenPx = (7.5 + 8.5 * state.aimArrowLengthFraction) * scale
        val tipPx = Offset(
            x = emitterPx.x + (cos(angleRad) * arrowLenPx).toFloat(),
            y = emitterPx.y - (sin(angleRad) * arrowLenPx).toFloat()
        )
        val arrowColor = if (state.isAiming) WarmAmber else CyanAccent.copy(alpha = 0.85f)
        drawLine(
            color = arrowColor,
            start = emitterPx,
            end = tipPx,
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Arrowhead wings
        val headLen = 11.dp.toPx()
        val leftWingAngle = angleRad + PI * 0.82
        val rightWingAngle = angleRad - PI * 0.82
        drawLine(
            color = arrowColor,
            start = tipPx,
            end = Offset(
                tipPx.x + (cos(leftWingAngle) * headLen).toFloat(),
                tipPx.y - (sin(leftWingAngle) * headLen).toFloat()
            ),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = arrowColor,
            start = tipPx,
            end = Offset(
                tipPx.x + (cos(rightWingAngle) * headLen).toFloat(),
                tipPx.y - (sin(rightWingAngle) * headLen).toFloat()
            ),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Maps world rg coordinates to screen pixels so the black hole at (0, 0) and the emitter at (r0, 0)
 * both sit comfortably inside the viewport with generous room for bent rays on all sides.
 */
private fun computeViewportTransform(
    width: Float,
    height: Float,
    emitterR0Rg: Double
): Pair<Offset, Double> {
    val spanX = emitterR0Rg + 34.0 // ~64 rg across horizontally
    val spanY = 56.0               // ~56 rg vertically
    val scale = min(width / spanX, height / spanY).coerceAtLeast(1.0)
    // Shift black hole slightly left of center so emitter at (+30 rg, 0) sits well inside right margin
    val bhCenter = Offset(
        x = width * 0.42f,
        y = height * 0.50f
    )
    return bhCenter to scale
}
