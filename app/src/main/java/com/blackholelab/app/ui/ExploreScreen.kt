package com.blackholelab.app.ui

import android.content.Intent
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackholelab.app.R
import com.blackholelab.app.data.GuidedLessonId
import com.blackholelab.app.model.ActiveSliderControl
import com.blackholelab.app.render.BlackHoleRenderer
import com.blackholelab.app.render.BlackHoleViewport
import com.blackholelab.app.render.supportsOpenGlEs30
import com.blackholelab.app.ui.theme.CyanAccent
import com.blackholelab.app.ui.theme.CyanContainer
import com.blackholelab.app.ui.theme.DeepSurface
import com.blackholelab.app.ui.theme.GlassSurface
import com.blackholelab.app.ui.theme.MutedSlate
import com.blackholelab.app.ui.theme.SoftWhite
import com.blackholelab.app.ui.theme.SpaceBlack
import com.blackholelab.app.ui.theme.SubtleBorder
import com.blackholelab.app.ui.theme.WarmAmber
import com.blackholelab.app.wallpaper.WallpaperHelper
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ExploreScreen(
    uiState: MainUiState,
    viewModel: BlackHoleViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val glSupported = remember { supportsOpenGlEs30(context) }

    var rendererRef by remember { mutableStateOf<BlackHoleRenderer?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val viewportOffsetY = when {
        !uiState.uiVisible -> 0.0f
        uiState.activeSlider != null -> if (isLandscape) 0.08f else 0.14f
        isLandscape -> 0.04f
        else -> 0.09f
    }

    val radii = uiState.scene.computeKerrRadii()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SpaceBlack)
    ) {
        if (glSupported && uiState.renderError == null) {
            BlackHoleViewport(
                sceneState = uiState.scene,
                compareState = uiState.compare,
                viewportOffsetY = viewportOffsetY,
                isInteracting = uiState.isInteracting,
                onRendererReady = { rendererRef = it },
                onFpsUpdated = viewModel::updateFps,
                onRenderError = viewModel::setRenderError,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DeepSurface,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = stringResource(R.string.render_error_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.renderError ?: stringResource(R.string.render_error_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftWhite
                        )
                    }
                }
            }
        }

        if (!uiState.compare.isActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { viewModel.toggleUiVisibility() })
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            viewModel.setInteracting(true)
                            if (pan.x != 0f || pan.y != 0f) {
                                viewModel.orbitCamera(
                                    deltaYawRad = -pan.x * 0.0065f,
                                    deltaPitchRad = pan.y * 0.0055f
                                )
                            }
                            if (zoom != 1f) {
                                viewModel.zoomCamera(zoom)
                            }
                            viewModel.setInteracting(false)
                        }
                    }
            )
        }

        if (uiState.compare.isActive) {
            CompareOverlay(
                compareState = uiState.compare,
                currentScene = uiState.scene,
                hideBottomBar = uiState.activeSlider != null,
                onDividerMoved = viewModel::updateDividerFraction,
                onAdjust = viewModel::openControlsSheet,
                onReplacePin = viewModel::replacePin,
                onRestorePin = viewModel::restorePin,
                onExitKeepingEdited = viewModel::exitCompareKeepingEdited,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (uiState.activeLesson == GuidedLessonId.MOVE_INNER_EDGE) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 96.dp, start = 12.dp, end = 12.dp),
                shape = RoundedCornerShape(14.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = stringResource(R.string.lesson_1_banner),
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftWhite
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = viewModel::startLessonMoveInnerEdge) {
                            Text(
                                text = stringResource(R.string.lesson_action_reset),
                                color = WarmAmber,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        TextButton(onClick = viewModel::exitLessonReturnToExplore) {
                            Text(
                                text = stringResource(R.string.lesson_action_return_explore),
                                color = CyanAccent,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.uiVisible && !uiState.compare.isActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KerrReadoutsCard(
                    radii = radii,
                    expanded = uiState.showReadoutsExpanded,
                    onToggleExpanded = viewModel::toggleReadoutsExpanded,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 460.dp)
                )

                Box {
                    FilledTonalIconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = GlassSurface,
                            contentColor = SoftWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = DeepSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_save_frame), color = CyanAccent) },
                            enabled = !uiState.isSavingFrame && rendererRef != null,
                            onClick = {
                                menuExpanded = false
                                val renderer = rendererRef ?: return@DropdownMenuItem
                                viewModel.onSaveFrameStarted()
                                renderer.requestCleanFrameCapture { res ->
                                    viewModel.onCapturedBitmapReady(res)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_set_wallpaper), color = CyanAccent) },
                            onClick = {
                                menuExpanded = false
                                scope.launch {
                                    viewModel.flushSettingsNow()
                                    WallpaperHelper.launchLiveWallpaperPicker(context)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_export_studio), color = WarmAmber) },
                            onClick = {
                                menuExpanded = false
                                showExportSheet = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_reset_camera), color = SoftWhite) },
                            onClick = {
                                menuExpanded = false
                                viewModel.resetCamera()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_reset_preset), color = SoftWhite) },
                            onClick = {
                                menuExpanded = false
                                viewModel.resetToActivePreset()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(
                                        if (uiState.showFps) R.string.action_hide_fps else R.string.action_show_fps
                                    ),
                                    color = SoftWhite
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                viewModel.toggleShowFps()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_info), color = SoftWhite) },
                            onClick = {
                                menuExpanded = false
                                viewModel.setShowInfoDialog(true)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_privacy), color = SoftWhite) },
                            onClick = {
                                menuExpanded = false
                                showPrivacyDialog = true
                            }
                        )
                    }
                }
            }
        }

        val saved = uiState.savedFrame
        val saveErr = uiState.saveError
        if (saved != null || saveErr != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 72.dp, start = 12.dp, end = 12.dp),
                shape = RoundedCornerShape(14.dp),
                color = DeepSurface,
                border = BorderStroke(
                    1.dp,
                    if (saved != null) CyanAccent.copy(alpha = 0.7f) else WarmAmber
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (saved != null) {
                            Text(
                                text = stringResource(R.string.save_frame_success, saved.width, saved.height),
                                style = MaterialTheme.typography.labelMedium,
                                color = SoftWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = saved.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate
                            )
                        } else {
                            Text(
                                text = saveErr ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmAmber
                            )
                        }
                    }
                    if (saved != null) {
                        TextButton(onClick = {
                            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(saved.contentUri, "image/png")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching { context.startActivity(openIntent) }
                        }) {
                            Text(stringResource(R.string.action_open_image), color = CyanAccent)
                        }
                        TextButton(onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, saved.contentUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(shareIntent, context.getString(R.string.action_share_image))
                                )
                            }
                        }) {
                            Text(stringResource(R.string.action_share_image), color = SoftWhite)
                        }
                    }
                    IconButton(onClick = viewModel::dismissSaveBanner) {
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

        if (uiState.showFps && uiState.uiVisible) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 64.dp, end = 12.dp),
                shape = RoundedCornerShape(10.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Text(
                    text = String.format(Locale.US, "%.0f FPS", uiState.fps),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = !uiState.uiVisible && !uiState.compare.isActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Surface(
                onClick = { viewModel.setUiVisible(true) },
                shape = RoundedCornerShape(999.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_show_ui),
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftWhite
                    )
                }
            }
        }

        if (uiState.activeSlider != null) {
            val activeControl = uiState.activeSlider
            FullscreenSliderBar(
                control = activeControl,
                scene = uiState.scene,
                onValueChanged = { value ->
                    when (activeControl) {
                        ActiveSliderControl.SPIN -> viewModel.setSpin(value)
                        ActiveSliderControl.TEMPERATURE -> viewModel.setTemperatureK(value)
                        ActiveSliderControl.MASS -> viewModel.setMassSolar(value)
                        ActiveSliderControl.OUTER_RADIUS -> viewModel.setOuterDiskRadiusRg(value)
                        ActiveSliderControl.THICKNESS -> viewModel.setDiskThickness(value.toFloat())
                        ActiveSliderControl.DENSITY -> viewModel.setDiskDensity(value.toFloat())
                        ActiveSliderControl.ROTATION_SPEED -> viewModel.setRotationSpeed(value.toFloat())
                    }
                },
                onReset = { viewModel.resetActiveSliderControl(activeControl) },
                onDone = viewModel::closeFullscreenSlider,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        } else if (uiState.uiVisible && !uiState.compare.isActive) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                shape = RoundedCornerShape(20.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = viewModel::openControlsSheet,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = SpaceBlack
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_controls),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val currentTime = rendererRef?.currentAnimationTimeSec ?: 0f
                            viewModel.pinCurrentScene(currentTime)
                        },
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftWhite)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.action_pin))
                    }

                    FilledTonalIconButton(
                        onClick = viewModel::togglePause,
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = CyanContainer,
                            contentColor = CyanAccent
                        )
                    ) {
                        Icon(
                            imageVector = if (uiState.scene.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = stringResource(
                                if (uiState.scene.isPaused) R.string.action_resume else R.string.action_pause
                            )
                        )
                    }
                }
            }
        }
    }

    if (uiState.showControlsSheet) {
        ControlsSheet(
            scene = uiState.scene,
            viewModel = viewModel,
            onDismiss = viewModel::closeControlsSheet
        )
    }

    if (showExportSheet) {
        ExportSheet(
            scene = uiState.scene,
            currentAnimTimeSec = rendererRef?.currentAnimationTimeSec ?: 0f,
            onFlushSettings = viewModel::flushSettingsNow,
            onDismiss = { showExportSheet = false }
        )
    }

    if (uiState.showInfoDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setShowInfoDialog(false) },
            containerColor = DeepSurface,
            titleContentColor = SoftWhite,
            textContentColor = MutedSlate,
            title = { Text(stringResource(R.string.info_dialog_title)) },
            text = { Text(stringResource(R.string.info_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { viewModel.setShowInfoDialog(false) }) {
                    Text(stringResource(R.string.action_close), color = CyanAccent)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = DeepSurface,
            titleContentColor = SoftWhite,
            textContentColor = MutedSlate,
            title = { Text(stringResource(R.string.privacy_dialog_title)) },
            text = { Text(stringResource(R.string.privacy_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.action_close), color = CyanAccent)
                }
            }
        )
    }
}
