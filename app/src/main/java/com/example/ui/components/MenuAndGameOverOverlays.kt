package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameMode
import com.example.game.SpeedPreset
import com.example.game.WallMode
import com.example.ui.SnakeUiState
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.CrimsonFood
import com.example.ui.theme.GoldCrystal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.SpaceBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun MainMenuOverlay(
    state: SnakeUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectWallMode: (WallMode) -> Unit,
    onSelectSpeed: (SpeedPreset) -> Unit,
    onStartGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SpaceBg.copy(alpha = 0.56f))
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            color = PanelElevated.copy(alpha = 0.94f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, BorderCyan),
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_grid),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        PanelElevated.copy(alpha = 0.65f),
                                        PanelElevated,
                                    )
                                )
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.title_snake_3d),
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.subtitle_arcade),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonCyan,
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SectionTitle(text = stringResource(R.string.mode_title))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ModeCard(
                            title = stringResource(R.string.mode_arena),
                            subtitle = stringResource(R.string.mode_arena_desc),
                            highScore = state.highScoreArena,
                            icon = Icons.Rounded.GridOn,
                            selected = state.mode == GameMode.ARENA,
                            testTag = "mode_arena_card",
                            onClick = { onSelectMode(GameMode.ARENA) },
                            modifier = Modifier.weight(1f),
                        )
                        ModeCard(
                            title = stringResource(R.string.mode_cube),
                            subtitle = stringResource(R.string.mode_cube_desc),
                            highScore = state.highScoreCube,
                            icon = Icons.Rounded.ViewInAr,
                            selected = state.mode == GameMode.CUBE_3D,
                            testTag = "mode_cube_card",
                            onClick = { onSelectMode(GameMode.CUBE_3D) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    SectionTitle(text = stringResource(R.string.walls_title))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OptionChip(
                            label = stringResource(R.string.walls_solid),
                            selected = state.wallMode == WallMode.SOLID,
                            testTag = "walls_solid_chip",
                            onClick = { onSelectWallMode(WallMode.SOLID) },
                            modifier = Modifier.weight(1f),
                        )
                        OptionChip(
                            label = stringResource(R.string.walls_teleport),
                            selected = state.wallMode == WallMode.TELEPORT,
                            testTag = "walls_teleport_chip",
                            onClick = { onSelectWallMode(WallMode.TELEPORT) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    SectionTitle(text = stringResource(R.string.speed_title))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OptionChip(
                            label = stringResource(R.string.speed_normal),
                            selected = state.speedPreset == SpeedPreset.NORMAL,
                            testTag = "speed_normal_chip",
                            onClick = { onSelectSpeed(SpeedPreset.NORMAL) },
                            modifier = Modifier.weight(1f),
                        )
                        OptionChip(
                            label = stringResource(R.string.speed_fast),
                            selected = state.speedPreset == SpeedPreset.FAST,
                            testTag = "speed_fast_chip",
                            onClick = { onSelectSpeed(SpeedPreset.FAST) },
                            modifier = Modifier.weight(1f),
                        )
                        OptionChip(
                            label = stringResource(R.string.speed_turbo),
                            selected = state.speedPreset == SpeedPreset.TURBO,
                            testTag = "speed_turbo_chip",
                            onClick = { onSelectSpeed(SpeedPreset.TURBO) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    PrimaryArcadeButton(
                        text = stringResource(R.string.btn_play),
                        icon = Icons.Rounded.PlayArrow,
                        testTag = "play_button",
                        onClick = onStartGame,
                    )
                }
            }
        }
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SpaceBg.copy(alpha = 0.65f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(),
            color = PanelElevated.copy(alpha = 0.96f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, BorderCyan),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.paused_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrimaryArcadeButton(
                    text = stringResource(R.string.btn_resume),
                    icon = Icons.Rounded.PlayArrow,
                    testTag = "resume_button",
                    onClick = onResume,
                )
                SecondaryArcadeButton(
                    text = stringResource(R.string.btn_restart),
                    icon = Icons.Rounded.Refresh,
                    testTag = "pause_restart_button",
                    onClick = onRestart,
                )
                SecondaryArcadeButton(
                    text = stringResource(R.string.btn_menu),
                    icon = Icons.Rounded.Home,
                    testTag = "pause_menu_button",
                    onClick = onOpenMenu,
                )
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    state: SnakeUiState,
    onRestart: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SpaceBg.copy(alpha = 0.68f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(),
            color = PanelElevated.copy(alpha = 0.96f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CrimsonFood.copy(alpha = 0.55f)),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.game_over_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrimsonFood,
                )

                if (state.isNewRecord) {
                    Surface(
                        color = GoldCrystal.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, GoldCrystal.copy(alpha = 0.7f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = GoldCrystal,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.new_record_badge),
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldCrystal,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ScoreSummaryBox(
                        label = stringResource(R.string.hud_score),
                        value = state.score.toString(),
                        color = NeonEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    ScoreSummaryBox(
                        label = stringResource(R.string.hud_best),
                        value = state.activeHighScore.toString(),
                        color = GoldCrystal,
                        modifier = Modifier.weight(1f),
                    )
                }

                PrimaryArcadeButton(
                    text = stringResource(R.string.btn_restart),
                    icon = Icons.Rounded.Refresh,
                    testTag = "gameover_restart_button",
                    onClick = onRestart,
                )
                SecondaryArcadeButton(
                    text = stringResource(R.string.btn_menu),
                    icon = Icons.Rounded.Home,
                    testTag = "gameover_menu_button",
                    onClick = onOpenMenu,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
    )
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    highScore: Int,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
        color = if (selected) Color(0xFF142B3E) else PanelGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) NeonEmerald else BorderCyan,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) NeonEmerald else NeonCyan,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "★ $highScore",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = AmberWarm,
                    ),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
        color = if (selected) Color(0xFF132D46) else PanelGlass,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) NeonCyan else BorderCyan,
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) NeonCyan else TextMuted,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun ScoreSummaryBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = PanelGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderCyan),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = color,
                ),
            )
        }
    }
}

@Composable
private fun PrimaryArcadeButton(
    text: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag(testTag),
        contentPadding = PaddingValues(),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(NeonEmerald, NeonCyan))),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SpaceBg,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = text.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = SpaceBg,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SecondaryArcadeButton(
    text: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderCyan),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NeonCyan,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
        )
    }
}
