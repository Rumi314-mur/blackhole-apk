package com.blackholelab.app.ui

import android.content.Intent
import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackholelab.app.R
import com.blackholelab.app.export.ExportMath
import com.blackholelab.app.export.OrbitVideoExporter
import com.blackholelab.app.export.PosterExporter
import com.blackholelab.app.export.SavedFrameResult
import com.blackholelab.app.export.SavedVideoResult
import com.blackholelab.app.model.SceneState
import com.blackholelab.app.ui.theme.CyanAccent
import com.blackholelab.app.ui.theme.DeepSurface
import com.blackholelab.app.ui.theme.ElevatedSurface
import com.blackholelab.app.ui.theme.MutedSlate
import com.blackholelab.app.ui.theme.SoftWhite
import com.blackholelab.app.ui.theme.SpaceBlack
import com.blackholelab.app.ui.theme.SubtleBorder
import com.blackholelab.app.ui.theme.WarmAmber
import com.blackholelab.app.wallpaper.WallpaperHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Modal bottom sheet for Wallpaper setup and high-resolution exports:
 * - Black Hole Wallpaper (3D Animated Live Wallpaper + Static Wallpaper)
 * - 3840-pixel-long-edge PNG Poster
 * - 12-second 1080p / 30 fps seamless 360-frame MediaCodec MP4 Orbit Video
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    scene: SceneState,
    currentAnimTimeSec: Float,
    onFlushSettings: suspend () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var exportJob by remember { mutableStateOf<Job?>(null) }
    var isExportingPoster by remember { mutableStateOf(false) }
    var isSettingStaticWallpaper by remember { mutableStateOf(false) }
    var isExportingVideo by remember { mutableStateOf(false) }
    var videoFrameDone by remember { mutableIntStateOf(0) }
    var videoProgress by remember { mutableFloatStateOf(0f) }
    var posterResult by remember { mutableStateOf<SavedFrameResult?>(null) }
    var videoResult by remember { mutableStateOf<SavedVideoResult?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val busy = isExportingPoster || isExportingVideo || isSettingStaticWallpaper

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = sheetState,
        containerColor = DeepSurface,
        contentColor = SoftWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.export_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = SoftWhite,
                fontWeight = FontWeight.Bold
            )

            // 1. Black Hole Wallpaper section (Live 3D + Static)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedSurface,
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.wallpaper_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.wallpaper_section_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (isSettingStaticWallpaper) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = CyanAccent
                        )
                    } else {
                        Button(
                            enabled = !busy,
                            onClick = {
                                statusMessage = null
                                scope.launch {
                                    onFlushSettings()
                                    val launched = WallpaperHelper.launchLiveWallpaperPicker(context)
                                    if (!launched) {
                                        statusMessage = context.getString(R.string.wallpaper_picker_unavailable)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanAccent,
                                contentColor = SpaceBlack
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.wallpaper_action_set_live),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            enabled = !busy,
                            onClick = {
                                statusMessage = null
                                isSettingStaticWallpaper = true
                                val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
                                val aw = if (isLandscape) 16 else 9
                                val ah = if (isLandscape) 9 else 16
                                exportJob = scope.launch {
                                    val res = PosterExporter.exportPoster(
                                        context = context,
                                        scene = scene,
                                        animTimeSec = currentAnimTimeSec,
                                        aspectWidth = aw,
                                        aspectHeight = ah
                                    )
                                    isSettingStaticWallpaper = false
                                    res.fold(
                                        onSuccess = { saved ->
                                            val opened = WallpaperHelper.launchStaticWallpaperSetter(context, saved.contentUri)
                                            if (!opened) {
                                                statusMessage = context.getString(R.string.wallpaper_picker_unavailable)
                                            }
                                        },
                                        onFailure = { err ->
                                            statusMessage = err.message ?: context.getString(R.string.wallpaper_picker_unavailable)
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Text(
                                text = stringResource(R.string.wallpaper_action_set_static),
                                color = SoftWhite
                            )
                        }
                    }
                }
            }

            // 2. 3840px Poster card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedSurface,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.export_poster_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.export_poster_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (isExportingPoster) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = CyanAccent
                        )
                    } else {
                        Button(
                            enabled = !busy,
                            onClick = {
                                statusMessage = null
                                posterResult = null
                                isExportingPoster = true
                                val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
                                val aw = if (isLandscape) 16 else 9
                                val ah = if (isLandscape) 9 else 16
                                exportJob = scope.launch {
                                    val res = PosterExporter.exportPoster(
                                        context = context,
                                        scene = scene,
                                        animTimeSec = currentAnimTimeSec,
                                        aspectWidth = aw,
                                        aspectHeight = ah
                                    )
                                    isExportingPoster = false
                                    res.fold(
                                        onSuccess = { posterResult = it },
                                        onFailure = { statusMessage = it.message ?: "Poster export failed." }
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanAccent,
                                contentColor = SpaceBlack
                            )
                        ) {
                            Text(stringResource(R.string.export_poster_action), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    posterResult?.let { saved ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.save_frame_success, saved.width, saved.height),
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftWhite
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    }
                }
            }

            // 3. 12s 1080p/30fps Orbit Video card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedSurface,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.export_video_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = WarmAmber,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.export_video_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (isExportingVideo) {
                        LinearProgressIndicator(
                            progress = { videoProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = WarmAmber
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.export_video_progress,
                                    videoFrameDone,
                                    ExportMath.ORBIT_VIDEO_TOTAL_FRAMES
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = SoftWhite
                            )
                            TextButton(onClick = { exportJob?.cancel() }) {
                                Text(stringResource(R.string.action_cancel), color = WarmAmber)
                            }
                        }
                    } else {
                        Button(
                            enabled = !busy,
                            onClick = {
                                statusMessage = null
                                videoResult = null
                                videoFrameDone = 0
                                videoProgress = 0f
                                isExportingVideo = true
                                exportJob = scope.launch {
                                    try {
                                        val res = OrbitVideoExporter.exportOrbitVideo(
                                            context = context,
                                            scene = scene,
                                            startAnimTimeSec = currentAnimTimeSec,
                                            onProgress = { done, total ->
                                                videoFrameDone = done
                                                videoProgress = done.toFloat() / total.toFloat()
                                            }
                                        )
                                        res.fold(
                                            onSuccess = { videoResult = it },
                                            onFailure = { statusMessage = it.message ?: "Video export failed." }
                                        )
                                    } catch (_: CancellationException) {
                                        statusMessage = context.getString(R.string.export_cancelled)
                                    } finally {
                                        isExportingVideo = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarmAmber,
                                contentColor = SpaceBlack
                            )
                        ) {
                            Text(stringResource(R.string.export_video_action), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    videoResult?.let { saved ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                R.string.export_video_success,
                                saved.width,
                                saved.height,
                                saved.frameCount
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftWhite
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(saved.contentUri, "video/mp4")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(openIntent) }
                            }) {
                                Text(stringResource(R.string.action_open_image), color = CyanAccent)
                            }
                            TextButton(onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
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
                    }
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmAmber
                )
            }

            OutlinedButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Text(stringResource(R.string.action_close), color = SoftWhite)
            }
        }
    }
}
