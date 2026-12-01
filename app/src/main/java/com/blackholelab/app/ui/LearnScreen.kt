package com.blackholelab.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackholelab.app.R
import com.blackholelab.app.data.BlackHolePreset
import com.blackholelab.app.data.BlackHolePresets
import com.blackholelab.app.ui.theme.CyanAccent
import com.blackholelab.app.ui.theme.CyanContainer
import com.blackholelab.app.ui.theme.DeepSurface
import com.blackholelab.app.ui.theme.MutedSlate
import com.blackholelab.app.ui.theme.SoftWhite
import com.blackholelab.app.ui.theme.SpaceBlack
import com.blackholelab.app.ui.theme.SubtleBorder
import com.blackholelab.app.ui.theme.WarmAmber

/**
 * Offline Learn & Presets destination (Stage 3 / Milestone 4).
 * Surfaces the 2 guided lessons and 3 offline black hole presets.
 */
@Composable
fun LearnScreen(
    activePresetId: String,
    onApplyPreset: (BlackHolePreset) -> Unit,
    onStartLessonMoveInnerEdge: () -> Unit,
    onStartLessonCatchOrEscape: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SpaceBlack)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.learn_title),
            style = MaterialTheme.typography.headlineSmall,
            color = SoftWhite,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.learn_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate
        )

        // Section 1: Two Short Guided Lessons
        Text(
            text = stringResource(R.string.learn_section_lessons),
            style = MaterialTheme.typography.titleMedium,
            color = WarmAmber,
            fontWeight = FontWeight.SemiBold
        )

        LessonCard(
            badge = stringResource(R.string.lesson_1_badge),
            title = stringResource(R.string.lesson_1_title),
            description = stringResource(R.string.lesson_1_desc),
            buttonLabel = stringResource(R.string.lesson_action_start),
            onStart = onStartLessonMoveInnerEdge
        )

        LessonCard(
            badge = stringResource(R.string.lesson_2_badge),
            title = stringResource(R.string.lesson_2_title),
            description = stringResource(R.string.lesson_2_desc),
            buttonLabel = stringResource(R.string.lesson_action_start),
            onStart = onStartLessonCatchOrEscape
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Section 2: Three Offline Presets
        Text(
            text = stringResource(R.string.learn_section_presets),
            style = MaterialTheme.typography.titleMedium,
            color = CyanAccent,
            fontWeight = FontWeight.SemiBold
        )

        BlackHolePresets.ALL.forEach { preset ->
            val isActive = preset.id == activePresetId
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = DeepSurface,
                border = BorderStroke(
                    1.dp,
                    if (isActive) CyanAccent.copy(alpha = 0.75f) else SubtleBorder
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = SoftWhite,
                            fontWeight = FontWeight.Bold
                        )
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = CyanContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.preset_active_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = preset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onApplyPreset(preset) },
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent)
                    ) {
                        Text(
                            text = stringResource(
                                if (isActive) R.string.preset_action_reset_open else R.string.preset_action_load
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonCard(
    badge: String,
    title: String,
    description: String,
    buttonLabel: String,
    onStart: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DeepSurface,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = CyanContainer
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = SoftWhite,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanAccent,
                    contentColor = SpaceBlack
                )
            ) {
                Text(text = buttonLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
