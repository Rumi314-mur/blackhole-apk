package com.blackholelab.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.blackholelab.app.R
import com.blackholelab.app.model.ActiveSliderControl
import com.blackholelab.app.model.RenderQuality
import com.blackholelab.app.model.SceneState
import com.blackholelab.app.physics.KerrPhysics
import com.blackholelab.app.ui.theme.CyanAccent
import com.blackholelab.app.ui.theme.CyanContainer
import com.blackholelab.app.ui.theme.DeepSurface
import com.blackholelab.app.ui.theme.ElevatedSurface
import com.blackholelab.app.ui.theme.MutedSlate
import com.blackholelab.app.ui.theme.SoftWhite
import com.blackholelab.app.ui.theme.SpaceBlack
import com.blackholelab.app.ui.theme.SubtleBorder
import com.blackholelab.app.ui.theme.WarmAmber
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ControlsSheet(
    scene: SceneState,
    viewModel: BlackHoleViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepSurface,
        contentColor = SoftWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.action_controls),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SoftWhite
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MutedSlate
                    )
                }
            }

            // Quick fullscreen slider launchers for Spin and Temperature (Section 1)
            Text(
                text = stringResource(R.string.section_quick_fullscreen),
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickFullscreenButton(
                    title = stringResource(R.string.control_spin),
                    value = Formatters.formatSpin(scene.physics.spin),
                    onClick = { viewModel.openFullscreenSlider(ActiveSliderControl.SPIN) },
                    modifier = Modifier.weight(1f)
                )
                QuickFullscreenButton(
                    title = stringResource(R.string.control_temperature),
                    value = Formatters.formatKelvin(scene.disk.temperatureK),
                    onClick = { viewModel.openFullscreenSlider(ActiveSliderControl.TEMPERATURE) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = DeepSurface,
                contentColor = CyanAccent
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.tab_physics_disk)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.tab_appearance)) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (selectedTab == 0) {
                    PhysicsAndDiskControls(scene = scene, viewModel = viewModel)
                } else {
                    AppearanceControls(scene = scene, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun QuickFullscreenButton(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CyanContainer,
        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftWhite.copy(alpha = 0.85f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold
                )
            }
            Icon(
                imageVector = Icons.Default.OpenInFull,
                contentDescription = stringResource(R.string.action_fullscreen_slider),
                tint = CyanAccent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhysicsAndDiskControls(
    scene: SceneState,
    viewModel: BlackHoleViewModel
) {
    val radii = scene.computeKerrRadii()

    // Spin
    SliderControlRow(
        label = stringResource(R.string.control_spin),
        valueText = Formatters.formatSpin(scene.physics.spin),
        description = stringResource(R.string.control_spin_desc),
        value = scene.physics.spin.toFloat(),
        range = KerrPhysics.MIN_SPIN.toFloat()..KerrPhysics.MAX_SPIN.toFloat(),
        onValueChange = { viewModel.setSpin(it.toDouble()) },
        onExpandFullscreen = { viewModel.openFullscreenSlider(ActiveSliderControl.SPIN) }
    )

    // Physics-linked inner edge switch
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = stringResource(R.string.control_physics_linked),
                style = MaterialTheme.typography.bodyMedium,
                color = SoftWhite,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = stringResource(R.string.control_physics_linked_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }
        Switch(
            checked = scene.physics.physicsLinkedInnerEdge,
            onCheckedChange = viewModel::setPhysicsLinkedInnerEdge,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SpaceBlack,
                checkedTrackColor = CyanAccent
            )
        )
    }

    // Temperature
    SliderControlRow(
        label = stringResource(R.string.control_temperature),
        valueText = Formatters.formatKelvin(scene.disk.temperatureK),
        description = stringResource(R.string.control_temperature_desc),
        value = log10(scene.disk.temperatureK).toFloat(),
        range = log10(1500.0).toFloat()..log10(40000.0).toFloat(),
        onValueChange = { viewModel.setTemperatureK(10.0.pow(it.toDouble())) },
        onExpandFullscreen = { viewModel.openFullscreenSlider(ActiveSliderControl.TEMPERATURE) }
    )

    // Mass (log-scale + readable numeric entry)
    var massInput by remember(scene.physics.massSolar) {
        mutableStateOf(
            if (scene.physics.massSolar >= 1000.0) {
                String.format(Locale.US, "%.0f", scene.physics.massSolar)
            } else {
                String.format(Locale.US, "%.1f", scene.physics.massSolar)
            }
        )
    }
    SliderControlRow(
        label = stringResource(R.string.control_mass),
        valueText = "${Formatters.formatMassSolar(scene.physics.massSolar)} (1 rg = ${Formatters.formatKm(radii.rgKm)})",
        description = stringResource(R.string.control_mass_desc),
        value = log10(scene.physics.massSolar).toFloat(),
        range = log10(KerrPhysics.MIN_MASS_SOLAR).toFloat()..log10(KerrPhysics.MAX_MASS_SOLAR).toFloat(),
        onValueChange = { viewModel.setMassSolar(10.0.pow(it.toDouble())) },
        onExpandFullscreen = { viewModel.openFullscreenSlider(ActiveSliderControl.MASS) }
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = massInput,
            onValueChange = { text ->
                massInput = text
                text.toDoubleOrNull()?.let { parsed ->
                    if (parsed >= KerrPhysics.MIN_MASS_SOLAR) {
                        viewModel.setMassSolar(parsed)
                    }
                }
            },
            label = { Text("Solar masses (M☉)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = {
                massInput.toDoubleOrNull()?.let { viewModel.setMassSolar(it) }
            }),
            modifier = Modifier.weight(1f)
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            "10 M☉" to 10.0,
            "100 M☉" to 100.0,
            "4.3×10⁶ M☉" to 4.3e6,
            "6.5×10⁹ M☉" to 6.5e9
        ).forEach { (chipLabel, massVal) ->
            FilterChip(
                selected = kotlin.math.abs(log10(scene.physics.massSolar) - log10(massVal)) < 0.05,
                onClick = { viewModel.setMassSolar(massVal) },
                label = { Text(chipLabel) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanContainer,
                    selectedLabelColor = CyanAccent
                )
            )
        }
    }

    // Outer Disk Radius
    val minOuter = (scene.effectiveInnerRadiusRg() + 2.0).toFloat()
    SliderControlRow(
        label = stringResource(R.string.control_outer_radius),
        valueText = Formatters.formatRg(scene.effectiveOuterRadiusRg()),
        description = stringResource(R.string.control_outer_radius_desc),
        value = scene.effectiveOuterRadiusRg().toFloat().coerceIn(minOuter, 36f),
        range = minOuter..36f,
        onValueChange = { viewModel.setOuterDiskRadiusRg(it.toDouble()) },
        onExpandFullscreen = { viewModel.openFullscreenSlider(ActiveSliderControl.OUTER_RADIUS) }
    )

    // Disk Thickness
    SliderControlRow(
        label = stringResource(R.string.control_thickness),
        valueText = String.format(Locale.US, "%.2f", scene.disk.thickness),
        description = stringResource(R.string.control_thickness_desc),
        value = scene.disk.thickness,
        range = 0.15f..1.20f,
        onValueChange = viewModel::setDiskThickness,
        onExpandFullscreen = { viewModel.openFullscreenSlider(ActiveSliderControl.THICKNESS) }
    )

    // Relative Visual Density
    SliderControlRow(
        label = stringResource(R.string.control_density),
        valueText = String.format(Locale.US, "%.2f×", scene.disk.relativeDensity),
        description = stringResource(R.string.control_density_desc),
        value = scene.disk.relativeDensity,
        range = 0.25f..2.20f,
        onValueChange = viewModel::setDiskDensity,
        onExpandFullscreen = { viewModel.openFullscreenSlider(ActiveSliderControl.DENSITY) }
    )

    // Rotation Speed
    SliderControlRow(
        label = stringResource(R.string.control_rotation_speed),
        valueText = String.format(Locale.US, "%.2f×", scene.disk.rotationSpeed),
        description = stringResource(R.string.control_rotation_speed_desc),
        value = scene.disk.rotationSpeed,
        range = 0.0f..3.0f,
        onValueChange = viewModel::setRotationSpeed,
        onExpandFullscreen = { viewModel.openFullscreenSlider(ActiveSliderControl.ROTATION_SPEED) }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceControls(
    scene: SceneState,
    viewModel: BlackHoleViewModel
) {
    SliderControlRow(
        label = stringResource(R.string.control_lensing),
        valueText = String.format(Locale.US, "%.2f", scene.appearance.lensingStrength),
        description = null,
        value = scene.appearance.lensingStrength,
        range = 0.0f..1.6f,
        onValueChange = viewModel::setLensingStrength,
        onExpandFullscreen = null
    )

    SliderControlRow(
        label = stringResource(R.string.control_brightness_asymmetry),
        valueText = String.format(Locale.US, "%.2f", scene.appearance.brightnessAsymmetry),
        description = null,
        value = scene.appearance.brightnessAsymmetry,
        range = 0.0f..1.4f,
        onValueChange = viewModel::setBrightnessAsymmetry,
        onExpandFullscreen = null
    )

    SliderControlRow(
        label = stringResource(R.string.control_bloom),
        valueText = String.format(Locale.US, "%.2f", scene.appearance.bloom),
        description = null,
        value = scene.appearance.bloom,
        range = 0.0f..1.0f,
        onValueChange = viewModel::setBloom,
        onExpandFullscreen = null
    )

    SliderControlRow(
        label = stringResource(R.string.control_exposure),
        valueText = String.format(Locale.US, "%.2f", scene.appearance.exposure),
        description = null,
        value = scene.appearance.exposure,
        range = 0.5f..1.8f,
        onValueChange = viewModel::setExposure,
        onExpandFullscreen = null
    )

    // Render Quality selector
    Column {
        Text(
            text = stringResource(R.string.control_quality),
            style = MaterialTheme.typography.bodyMedium,
            color = SoftWhite,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                RenderQuality.AUTO to stringResource(R.string.quality_auto),
                RenderQuality.LOW to stringResource(R.string.quality_low),
                RenderQuality.MEDIUM to stringResource(R.string.quality_medium),
                RenderQuality.HIGH to stringResource(R.string.quality_high)
            ).forEach { (quality, qLabel) ->
                FilterChip(
                    selected = scene.appearance.quality == quality,
                    onClick = { viewModel.setRenderQuality(quality) },
                    label = { Text(qLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanContainer,
                        selectedLabelColor = CyanAccent
                    )
                )
            }
        }
    }

    // Reduced Motion toggle
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = stringResource(R.string.control_reduced_motion),
                style = MaterialTheme.typography.bodyMedium,
                color = SoftWhite,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = stringResource(R.string.control_reduced_motion_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }
        Switch(
            checked = scene.appearance.reducedMotion,
            onCheckedChange = viewModel::setReducedMotion,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SpaceBlack,
                checkedTrackColor = CyanAccent
            )
        )
    }

    OutlinedButton(
        onClick = viewModel::resetAppearance,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmAmber),
        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f))
    ) {
        Text(stringResource(R.string.action_reset_appearance))
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    valueText: String,
    description: String?,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onExpandFullscreen: (() -> Unit)?
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftWhite,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent
                )
            }
            if (onExpandFullscreen != null) {
                IconButton(
                    onClick = onExpandFullscreen,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = stringResource(R.string.action_fullscreen_slider),
                        tint = CyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CyanAccent,
                activeTrackColor = CyanAccent,
                inactiveTrackColor = ElevatedSurface
            )
        )
    }
}
