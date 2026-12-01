package com.blackholelab.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackholelab.app.R
import com.blackholelab.app.model.ActiveSliderControl
import com.blackholelab.app.model.SceneState
import com.blackholelab.app.physics.KerrPhysics
import com.blackholelab.app.ui.theme.CyanAccent
import com.blackholelab.app.ui.theme.CyanContainer
import com.blackholelab.app.ui.theme.GlassSurface
import com.blackholelab.app.ui.theme.MutedSlate
import com.blackholelab.app.ui.theme.SoftWhite
import com.blackholelab.app.ui.theme.SpaceBlack
import com.blackholelab.app.ui.theme.SubtleBorder
import com.blackholelab.app.ui.theme.WarmAmber
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

/**
 * Fullscreen bottom slider bar (Section 1):
 * - Collapses the Controls sheet into a single compact bottom bar so the whole disk stays visible.
 * - Leaves the exposed black hole scene open to orbit drag and pinch zoom.
 * - Includes increment/decrement buttons (48 dp touch targets), Reset, and Done.
 * - Uses systemGestureExclusion() so horizontal dragging does not conflict with Android back gestures.
 */
@Composable
fun FullscreenSliderBar(
    control: ActiveSliderControl,
    scene: SceneState,
    onValueChanged: (Double) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val radii = scene.computeKerrRadii()

    val label: String
    val valueText: String
    val subtitleText: String?
    val sliderValue: Float
    val sliderRange: ClosedFloatingPointRange<Float>
    val stepDelta: Double
    val toDomain: (Float) -> Double

    when (control) {
        ActiveSliderControl.SPIN -> {
            label = stringResource(R.string.control_spin)
            valueText = Formatters.formatSpin(scene.physics.spin)
            subtitleText = "ISCO ${Formatters.formatRg(radii.iscoRg)} · r_h ${Formatters.formatRg(radii.eventHorizonRg)}"
            sliderValue = scene.physics.spin.toFloat()
            sliderRange = KerrPhysics.MIN_SPIN.toFloat()..KerrPhysics.MAX_SPIN.toFloat()
            stepDelta = 0.05
            toDomain = { it.toDouble() }
        }
        ActiveSliderControl.TEMPERATURE -> {
            label = stringResource(R.string.control_temperature)
            valueText = Formatters.formatKelvin(scene.disk.temperatureK)
            subtitleText = null
            // Log-scale slider for perceptually smooth temperature control
            sliderValue = log10(scene.disk.temperatureK).toFloat()
            sliderRange = log10(1500.0).toFloat()..log10(40000.0).toFloat()
            stepDelta = 500.0
            toDomain = { 10.0.pow(it.toDouble()) }
        }
        ActiveSliderControl.MASS -> {
            label = stringResource(R.string.control_mass)
            valueText = Formatters.formatMassSolar(scene.physics.massSolar)
            subtitleText = "1 rg = ${Formatters.formatKm(radii.rgKm)}"
            sliderValue = log10(scene.physics.massSolar).toFloat()
            sliderRange = log10(KerrPhysics.MIN_MASS_SOLAR).toFloat()..log10(KerrPhysics.MAX_MASS_SOLAR).toFloat()
            stepDelta = 0.0 // handled multiplicatively below
            toDomain = { 10.0.pow(it.toDouble()) }
        }
        ActiveSliderControl.OUTER_RADIUS -> {
            val minOuter = (scene.effectiveInnerRadiusRg() + 2.0).toFloat()
            label = stringResource(R.string.control_outer_radius)
            valueText = Formatters.formatRg(scene.effectiveOuterRadiusRg())
            subtitleText = null
            sliderValue = scene.effectiveOuterRadiusRg().toFloat().coerceIn(minOuter, 36f)
            sliderRange = minOuter..36f
            stepDelta = 1.0
            toDomain = { it.toDouble() }
        }
        ActiveSliderControl.THICKNESS -> {
            label = stringResource(R.string.control_thickness)
            valueText = String.format(Locale.US, "%.2f", scene.disk.thickness)
            subtitleText = null
            sliderValue = scene.disk.thickness
            sliderRange = 0.15f..1.20f
            stepDelta = 0.05
            toDomain = { it.toDouble() }
        }
        ActiveSliderControl.DENSITY -> {
            label = stringResource(R.string.control_density)
            valueText = String.format(Locale.US, "%.2f×", scene.disk.relativeDensity)
            subtitleText = null
            sliderValue = scene.disk.relativeDensity
            sliderRange = 0.25f..2.20f
            stepDelta = 0.10
            toDomain = { it.toDouble() }
        }
        ActiveSliderControl.ROTATION_SPEED -> {
            label = stringResource(R.string.control_rotation_speed)
            valueText = String.format(Locale.US, "%.2f×", scene.disk.rotationSpeed)
            subtitleText = null
            sliderValue = scene.disk.rotationSpeed
            sliderRange = 0.0f..3.0f
            stepDelta = 0.25
            toDomain = { it.toDouble() }
        }
    }

    val currentDomainValue: Double = when (control) {
        ActiveSliderControl.SPIN -> scene.physics.spin
        ActiveSliderControl.TEMPERATURE -> scene.disk.temperatureK
        ActiveSliderControl.MASS -> scene.physics.massSolar
        ActiveSliderControl.OUTER_RADIUS -> scene.effectiveOuterRadiusRg()
        ActiveSliderControl.THICKNESS -> scene.disk.thickness.toDouble()
        ActiveSliderControl.DENSITY -> scene.disk.relativeDensity.toDouble()
        ActiveSliderControl.ROTATION_SPEED -> scene.disk.rotationSpeed.toDouble()
    }

    val decLabel = stringResource(R.string.action_decrease)
    val incLabel = stringResource(R.string.action_increase)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .systemGestureExclusion(),
        shape = RoundedCornerShape(20.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (subtitleText != null) {
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmAmber
                        )
                    }
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium,
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        val next = if (control == ActiveSliderControl.MASS) {
                            currentDomainValue / 2.0
                        } else {
                            currentDomainValue - stepDelta
                        }
                        onValueChanged(next)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "$decLabel $label" },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = CyanContainer,
                        contentColor = CyanAccent
                    )
                ) {
                    Icon(Icons.Default.Remove, contentDescription = null)
                }

                Slider(
                    value = sliderValue.coerceIn(sliderRange.start, sliderRange.endInclusive),
                    onValueChange = { onValueChanged(toDomain(it)) },
                    valueRange = sliderRange,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .systemGestureExclusion(),
                    colors = SliderDefaults.colors(
                        thumbColor = CyanAccent,
                        activeTrackColor = CyanAccent,
                        inactiveTrackColor = MutedSlate.copy(alpha = 0.3f)
                    )
                )

                FilledTonalIconButton(
                    onClick = {
                        val next = if (control == ActiveSliderControl.MASS) {
                            currentDomainValue * 2.0
                        } else {
                            currentDomainValue + stepDelta
                        }
                        onValueChanged(next)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "$incLabel $label" },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = CyanContainer,
                        contentColor = CyanAccent
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onReset) {
                    Text(
                        text = stringResource(R.string.action_reset),
                        color = MutedSlate
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanAccent,
                        contentColor = SpaceBlack
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_done),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
