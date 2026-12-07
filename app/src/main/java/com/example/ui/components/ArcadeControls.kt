package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameMode
import com.example.game.ScreenMove
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.abs

@Composable
fun ArcadeControls(
    mode: GameMode,
    headY: Int,
    onMove: (ScreenMove) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val triggerMove: (ScreenMove) -> Unit = { move ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onMove(move)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.hint_camera),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted.copy(alpha = 0.78f),
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth(),
            horizontalArrangement = if (mode == GameMode.CUBE_3D) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.Center
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DirectionalPad(
                onMove = triggerMove,
            )

            if (mode == GameMode.CUBE_3D) {
                ElevationPad(
                    headY = headY,
                    maxY = mode.sizeY,
                    onMove = triggerMove,
                )
            }
        }
    }
}

@Composable
private fun DirectionalPad(
    onMove: (ScreenMove) -> Unit,
) {
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    Surface(
        color = PanelGlass,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, BorderCyan),
        modifier = Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = {
                    dragAccumX = 0f
                    dragAccumY = 0f
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    dragAccumX += dragAmount.x
                    dragAccumY += dragAmount.y
                    val threshold = 42f
                    if (abs(dragAccumX) > threshold || abs(dragAccumY) > threshold) {
                        if (abs(dragAccumX) > abs(dragAccumY)) {
                            onMove(if (dragAccumX > 0f) ScreenMove.RIGHT else ScreenMove.LEFT)
                        } else {
                            onMove(if (dragAccumY > 0f) ScreenMove.DOWN else ScreenMove.UP)
                        }
                        dragAccumX = 0f
                        dragAccumY = 0f
                    }
                },
            )
        },
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            DpadButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.cd_move_up),
                tint = NeonEmerald,
                testTag = "dpad_up",
                onClick = { onMove(ScreenMove.UP) },
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(38.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DpadButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_move_left),
                    tint = NeonCyan,
                    testTag = "dpad_left",
                    onClick = { onMove(ScreenMove.LEFT) },
                )
                DpadButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_move_right),
                    tint = NeonCyan,
                    testTag = "dpad_right",
                    onClick = { onMove(ScreenMove.RIGHT) },
                )
            }
            DpadButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.cd_move_down),
                tint = NeonEmerald,
                testTag = "dpad_down",
                onClick = { onMove(ScreenMove.DOWN) },
            )
        }
    }
}

@Composable
private fun DpadButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(54.dp)
            .testTag(testTag),
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = Color(0xFF172542),
            contentColor = tint,
        ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(30.dp),
        )
    }
}

@Composable
private fun ElevationPad(
    headY: Int,
    maxY: Int,
    onMove: (ScreenMove) -> Unit,
) {
    Surface(
        color = PanelGlass,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, BorderCyan),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = { onMove(ScreenMove.ELEVATE_UP) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .width(96.dp)
                    .height(54.dp)
                    .testTag("elevate_up_button"),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF162C3D),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = stringResource(R.string.cd_move_elevate_up),
                        tint = NeonEmerald,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ctrl_up_z),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
            }

            Box(
                modifier = Modifier.padding(vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Y: ${headY + 1}/$maxY",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = NeonCyan,
                    ),
                )
            }

            Surface(
                onClick = { onMove(ScreenMove.ELEVATE_DOWN) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .width(96.dp)
                    .height(54.dp)
                    .testTag("elevate_down_button"),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF162542),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = stringResource(R.string.cd_move_elevate_down),
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ctrl_down_z),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
            }
        }
    }
}
