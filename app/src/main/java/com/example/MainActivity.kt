package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePhase
import com.example.render.SnakeGLViewport
import com.example.ui.SnakeViewModel
import com.example.ui.components.ArcadeControls
import com.example.ui.components.GameOverOverlay
import com.example.ui.components.HudOverlay
import com.example.ui.components.MainMenuOverlay
import com.example.ui.components.PauseOverlay
import com.example.ui.theme.Snake3DTheme
import com.example.ui.theme.SpaceBg

class MainActivity : ComponentActivity() {

    private val viewModel: SnakeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            Snake3DTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                BackHandler(enabled = state.phase != GamePhase.MENU) {
                    when (state.phase) {
                        GamePhase.PLAYING -> viewModel.pauseGame()
                        GamePhase.PAUSED, GamePhase.GAME_OVER -> viewModel.openMenu()
                        GamePhase.MENU -> Unit
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SpaceBg),
                ) {
                    SnakeGLViewport(
                        renderer = viewModel.renderer,
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (state.phase == GamePhase.PLAYING || state.phase == GamePhase.PAUSED) {
                        HudOverlay(
                            state = state,
                            onCycleCamera = viewModel::cycleCameraPreset,
                            onToggleMute = viewModel::toggleMute,
                            onPause = viewModel::pauseGame,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding(),
                        )
                    }

                    if (state.phase == GamePhase.PLAYING) {
                        ArcadeControls(
                            mode = state.mode,
                            headY = state.headY,
                            onMove = viewModel::onScreenMove,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding(),
                        )
                    }

                    when (state.phase) {
                        GamePhase.MENU -> {
                            MainMenuOverlay(
                                state = state,
                                onSelectMode = viewModel::selectMode,
                                onSelectWallMode = viewModel::selectWallMode,
                                onSelectSpeed = viewModel::selectSpeed,
                                onStartGame = viewModel::startGame,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                            )
                        }
                        GamePhase.PAUSED -> {
                            PauseOverlay(
                                onResume = viewModel::resumeGame,
                                onRestart = viewModel::startGame,
                                onOpenMenu = viewModel::openMenu,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                            )
                        }
                        GamePhase.GAME_OVER -> {
                            GameOverOverlay(
                                state = state,
                                onRestart = viewModel::startGame,
                                onOpenMenu = viewModel::openMenu,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                            )
                        }
                        GamePhase.PLAYING -> Unit
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.pauseGame()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.handleHardwareKeyDown(keyCode)) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
