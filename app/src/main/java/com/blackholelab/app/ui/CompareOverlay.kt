package com.blackholelab.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.blackholelab.app.R
import com.blackholelab.app.model.CompareState
import com.blackholelab.app.model.SceneState
import com.blackholelab.app.model.formatCompareChangeSummary
import com.blackholelab.app.ui.theme.CyanAccent
import com.blackholelab.app.ui.theme.GlassSurface
import com.blackholelab.app.ui.theme.MutedSlate
import com.blackholelab.app.ui.theme.SoftWhite
import com.blackholelab.app.ui.theme.SpaceBlack
import com.blackholelab.app.ui.theme.SubtleBorder
import com.blackholelab.app.ui.theme.WarmAmber
import kotlin.math.roundToInt

/**
 * Fullscreen Before/After comparison overlay (Section 1):
 * - Draggable vertical divider aligned with the GPU split shader's uDividerX.
 * - Left = Pinned snapshot, Right = Edited scene (time frozen, camera locked).
 * - Displays concise change summary (e.g. "Spin +0.00 -> +0.50").
 * - Supports Adjust, Replace Pin, Restore Pin, and Done (exit keeping edited).
 */
@Composable
fun CompareOverlay(
    compareState: CompareState,
    currentScene: SceneState,
    hideBottomBar: Boolean,
    onDividerMoved: (Float) -> Unit,
    onAdjust: () -> Unit,
    onReplacePin: () -> Unit,
    onRestorePin: () -> Unit,
    onExitKeepingEdited: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = compareState.snapshot ?: return
    val changeSummary = formatCompareChangeSummary(snapshot.scene, currentScene)
    val dividerCd = stringResource(R.string.compare_divider_cd)
    val latestDivider by rememberUpdatedState(compareState.dividerFraction)
    val latestOnDividerMoved by rememberUpdatedState(onDividerMoved)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
        val dividerX = (compareState.dividerFraction * widthPx).roundToInt()
        val handleWidthDp = 48.dp
        val handleHalfPx = with(LocalDensity.current) { (handleWidthDp / 2).toPx() }.roundToInt()

        // Full-height vertical divider line + 48 dp horizontal drag hit zone
        Box(
            modifier = Modifier
                .offset { IntOffset(dividerX - handleHalfPx, 0) }
                .width(handleWidthDp)
                .fillMaxHeight()
                .semantics { contentDescription = dividerCd }
                .pointerInput(widthPx) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val next = (latestDivider + dragAmount / widthPx)
                            .coerceIn(0.05f, 0.95f)
                        latestOnDividerMoved(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(CyanAccent.copy(alpha = 0.85f))
            )
            Surface(
                shape = CircleShape,
                color = GlassSurface,
                border = BorderStroke(1.5.dp, CyanAccent),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Top labels: Pinned (left), Edited (right), and change summary
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GlassSurface,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text(
                        text = stringResource(R.string.compare_pinned_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GlassSurface,
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = stringResource(R.string.compare_edited_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = changeSummary ?: stringResource(R.string.compare_no_changes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (changeSummary != null) WarmAmber else SoftWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.compare_locked_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            }
        }

        // Bottom Compare actions (hidden while Fullscreen Slider is open)
        if (!hideBottomBar) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                shape = RoundedCornerShape(18.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onAdjust,
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.compare_action_adjust),
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onReplacePin,
                        border = BorderStroke(1.dp, SubtleBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftWhite)
                    ) {
                        Text(
                            text = stringResource(R.string.compare_action_replace),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onRestorePin,
                        border = BorderStroke(1.dp, SubtleBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftWhite)
                    ) {
                        Text(
                            text = stringResource(R.string.compare_action_restore),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onExitKeepingEdited,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = SpaceBlack
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.compare_action_exit),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
