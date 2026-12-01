package com.blackholelab.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackholelab.app.R
import com.blackholelab.app.physics.KerrPhysics
import com.blackholelab.app.ui.theme.CyanAccent
import com.blackholelab.app.ui.theme.GlassSurface
import com.blackholelab.app.ui.theme.MutedSlate
import com.blackholelab.app.ui.theme.SoftWhite
import com.blackholelab.app.ui.theme.SubtleBorder
import com.blackholelab.app.ui.theme.WarmAmber

/**
 * Compact top readout pill that expands to show full analytical Kerr radius names,
 * tap-to-explain descriptions, and a labeled coordinate-radius schematic.
 */
@Composable
fun KerrReadoutsCard(
    radii: KerrPhysics.KerrRadii,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedExplanation by remember { mutableStateOf<Int?>(null) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.kerr_approx_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                    Text(
                        text = "r_h ${Formatters.formatRg(radii.eventHorizonRg)} · " +
                            "r_ph ${Formatters.formatRg(radii.photonOrbitRg)} · " +
                            "ISCO ${Formatters.formatRg(radii.iscoRg)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftWhite,
                        fontWeight = FontWeight.Medium
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(R.string.kerr_readouts_title),
                    tint = CyanAccent
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${Formatters.formatMassSolar(radii.massSolar)} · Spin a* = ${Formatters.formatSpin(radii.clampedSpin)} · 1 rg = ${Formatters.formatKm(radii.rgKm)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )

                    RadiusReadoutRow(
                        title = stringResource(R.string.kerr_horizon_label),
                        rgText = Formatters.formatRg(radii.eventHorizonRg),
                        kmText = Formatters.formatKm(radii.eventHorizonKm),
                        accent = Color(0xFF94A3B8),
                        explanation = stringResource(R.string.kerr_horizon_explain),
                        isSelected = selectedExplanation == 0,
                        onClick = { selectedExplanation = if (selectedExplanation == 0) null else 0 }
                    )

                    RadiusReadoutRow(
                        title = stringResource(R.string.kerr_photon_label),
                        rgText = Formatters.formatRg(radii.photonOrbitRg),
                        kmText = Formatters.formatKm(radii.photonOrbitKm),
                        accent = CyanAccent,
                        explanation = stringResource(R.string.kerr_photon_explain),
                        isSelected = selectedExplanation == 1,
                        onClick = { selectedExplanation = if (selectedExplanation == 1) null else 1 }
                    )

                    RadiusReadoutRow(
                        title = stringResource(R.string.kerr_isco_label),
                        rgText = Formatters.formatRg(radii.iscoRg),
                        kmText = Formatters.formatKm(radii.iscoKm),
                        accent = WarmAmber,
                        explanation = stringResource(R.string.kerr_isco_explain),
                        isSelected = selectedExplanation == 2,
                        onClick = { selectedExplanation = if (selectedExplanation == 2) null else 2 }
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.kerr_schematic_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    CoordinateRadiusSchematic(radii = radii)
                    Text(
                        text = stringResource(R.string.kerr_schematic_caption),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                    Text(
                        text = stringResource(R.string.kerr_spin_convention),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun RadiusReadoutRow(
    title: String,
    rgText: String,
    kmText: String,
    accent: Color,
    explanation: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color(0x661A2233),
        border = BorderStroke(1.dp, if (isSelected) accent else SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = rgText,
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = kmText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            }
            AnimatedVisibility(visible = isSelected) {
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftWhite.copy(alpha = 0.88f),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

/**
 * Labeled coordinate-radius schematic showing r_h, r_ph, and r_ISCO on a shared radial scale
 * (0 to 10 rg) so the viewer can see how spin shifts the prograde/retrograde orbits.
 */
@Composable
private fun CoordinateRadiusSchematic(
    radii: KerrPhysics.KerrRadii,
    modifier: Modifier = Modifier
) {
    val maxScaleRg = 10.0f
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        val leftX = 12.dp.toPx()
        val rightX = size.width - 12.dp.toPx()
        val cy = size.height * 0.55f
        val span = (rightX - leftX).coerceAtLeast(1f)

        fun xFor(rg: Double): Float = leftX + ((rg.toFloat() / maxScaleRg).coerceIn(0f, 1f)) * span

        // Base radial axis
        drawLine(
            color = Color(0x559AA8BC),
            start = Offset(leftX, cy),
            end = Offset(rightX, cy),
            strokeWidth = 2.dp.toPx()
        )

        // Horizon filled segment (0 -> r_h)
        val xH = xFor(radii.eventHorizonRg)
        drawLine(
            color = Color(0xFF64748B),
            start = Offset(leftX, cy),
            end = Offset(xH, cy),
            strokeWidth = 8.dp.toPx()
        )
        drawCircle(
            color = Color(0xFF94A3B8),
            radius = 5.dp.toPx(),
            center = Offset(xH, cy)
        )

        // Photon orbit marker
        val xPh = xFor(radii.photonOrbitRg)
        drawCircle(
            color = CyanAccent,
            radius = 6.dp.toPx(),
            center = Offset(xPh, cy),
            style = Stroke(width = 2.5.dp.toPx())
        )

        // ISCO marker
        val xIsco = xFor(radii.iscoRg)
        drawCircle(
            color = WarmAmber,
            radius = 6.5.dp.toPx(),
            center = Offset(xIsco, cy)
        )
    }
}
