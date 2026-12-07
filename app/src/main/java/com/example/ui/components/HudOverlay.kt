package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BonusCrystal
import com.example.game.CameraPreset
import com.example.game.GamePhase
import com.example.ui.SnakeUiState
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.GoldCrystal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.util.Locale

@Composable
fun HudOverlay(
    state: SnakeUiState,
    onCycleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatGlassCard(
                    label = stringResource(R.string.hud_score),
                    value = state.score.toString(),
                    accentBrush = Brush.horizontalGradient(listOf(NeonEmerald, NeonCyan)),
                    modifier = Modifier.testTag("hud_score_card"),
                )
                StatGlassCard(
                    label = stringResource(R.string.hud_best),
                    value = state.activeHighScore.toString(),
                    accentBrush = Brush.horizontalGradient(listOf(GoldCrystal, AmberWarm)),
                    modifier = Modifier.testTag("hud_best_card"),
                )
                if (state.phase == GamePhase.PLAYING || state.phase == GamePhase.PAUSED) {
                    StatGlassCard(
                        label = stringResource(R.string.hud_speed),
                        value = String.format(Locale.US, "%.1fx", state.speedMultiplier),
                        accentBrush = Brush.horizontalGradient(listOf(NeonCyan, NeonEmerald)),
                        modifier = Modifier.testTag("hud_speed_card"),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudActionIconButton(
                    onClick = onCycleCamera,
                    contentDescription = stringResource(R.string.cd_camera_preset) + ": " + cameraLabel(state.cameraPreset),
                    testTag = "camera_preset_button",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = NeonCyan,
                    )
                }

                HudActionIconButton(
                    onClick = onToggleMute,
                    contentDescription = stringResource(R.string.cd_sound_toggle),
                    testTag = "sound_toggle_button",
                ) {
                    Icon(
                        imageVector = if (state.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (state.isMuted) TextMuted else NeonEmerald,
                    )
                }

                if (state.phase == GamePhase.PLAYING) {
                    HudActionIconButton(
                        onClick = onPause,
                        contentDescription = stringResource(R.string.cd_pause),
                        testTag = "pause_button",
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = TextPrimary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedVisibility(
            visible = state.phase == GamePhase.PLAYING && state.bonusCrystal != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
        ) {
            state.bonusCrystal?.let { bonus ->
                BonusCrystalBanner(bonus = bonus)
            }
        }
    }
}

@Composable
private fun StatGlassCard(
    label: String,
    value: String,
    accentBrush: Brush,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = PanelGlass,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderCyan),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    brush = accentBrush,
                ),
            )
        }
    }
}

@Composable
private fun HudActionIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    content: @Composable () -> Unit,
) {
    Surface(
        color = PanelGlass,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderCyan),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .testTag(testTag),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = PanelGlass,
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

@Composable
private fun BonusCrystalBanner(bonus: BonusCrystal) {
    Surface(
        modifier = Modifier
            .widthIn(max = 300.dp)
            .fillMaxWidth()
            .testTag("bonus_crystal_banner"),
        color = PanelGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldCrystal.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = GoldCrystal,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.hud_bonus),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldCrystal,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = String.format(Locale.US, "%.1fs", bonus.remainingSeconds),
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = GoldCrystal,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { bonus.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(PanelGlass),
                color = GoldCrystal,
                trackColor = GoldCrystal.copy(alpha = 0.18f),
            )
        }
    }
}

@Composable
private fun cameraLabel(preset: CameraPreset): String = when (preset) {
    CameraPreset.ISOMETRIC -> stringResource(R.string.camera_iso)
    CameraPreset.HIGH -> stringResource(R.string.camera_high)
    CameraPreset.LOW -> stringResource(R.string.camera_low)
    CameraPreset.SIDE -> stringResource(R.string.camera_side)
}
