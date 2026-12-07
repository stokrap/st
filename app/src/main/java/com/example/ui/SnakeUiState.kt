package com.example.ui

import com.example.game.BonusCrystal
import com.example.game.CameraPreset
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.SpeedPreset
import com.example.game.WallMode

data class SnakeUiState(
    val mode: GameMode = GameMode.ARENA,
    val wallMode: WallMode = WallMode.SOLID,
    val speedPreset: SpeedPreset = SpeedPreset.NORMAL,
    val phase: GamePhase = GamePhase.MENU,
    val score: Int = 0,
    val highScoreArena: Int = 0,
    val highScoreCube: Int = 0,
    val speedMultiplier: Float = 1.0f,
    val headY: Int = 0,
    val bonusCrystal: BonusCrystal? = null,
    val isMuted: Boolean = false,
    val isNewRecord: Boolean = false,
    val cameraPreset: CameraPreset = CameraPreset.ISOMETRIC,
) {
    val activeHighScore: Int
        get() = if (mode == GameMode.ARENA) highScoreArena else highScoreCube
}
