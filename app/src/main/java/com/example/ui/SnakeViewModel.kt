package com.example.ui

import android.app.Application
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePreferencesRepository
import com.example.game.CameraPreset
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.ScreenMove
import com.example.game.SnakeEngine
import com.example.game.SpeedPreset
import com.example.game.SynthAudioEngine
import com.example.game.WallMode
import com.example.render.SnakeGLRenderer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SnakeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GamePreferencesRepository(application.applicationContext)
    private val engine = SnakeEngine()
    private val audio = SynthAudioEngine()

    @Volatile
    private var currentCameraYawDeg: Float = CameraPreset.ISOMETRIC.yawDeg

    val renderer = SnakeGLRenderer(
        onCameraYawChanged = { yaw -> currentCameraYawDeg = yaw },
    )

    private val _uiState = MutableStateFlow(SnakeUiState())
    val uiState: StateFlow<SnakeUiState> = _uiState.asStateFlow()

    private var gameLoopJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = repository.preferencesFlow.first()
            audio.isMuted = saved.isMuted
            engine.reset(
                mode = saved.mode,
                wallMode = saved.wallMode,
                speedPreset = saved.speedPreset,
                startPlaying = false,
            )
            renderer.snapshot = engine.snapshot(1f)
            _uiState.update {
                it.copy(
                    mode = saved.mode,
                    wallMode = saved.wallMode,
                    speedPreset = saved.speedPreset,
                    highScoreArena = saved.highScoreArena,
                    highScoreCube = saved.highScoreCube,
                    isMuted = saved.isMuted,
                    phase = GamePhase.MENU,
                )
            }

            repository.preferencesFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        highScoreArena = prefs.highScoreArena,
                        highScoreCube = prefs.highScoreCube,
                        isMuted = prefs.isMuted,
                    )
                }
            }
        }
    }

    fun selectMode(mode: GameMode) {
        audio.playUiClick()
        val state = _uiState.value
        engine.configure(mode = mode, wallMode = state.wallMode, speedPreset = state.speedPreset)
        renderer.snapshot = engine.snapshot(1f)
        _uiState.update { it.copy(mode = mode) }
        viewModelScope.launch {
            repository.saveSettings(mode, state.wallMode, state.speedPreset)
        }
    }

    fun selectWallMode(wallMode: WallMode) {
        audio.playUiClick()
        val state = _uiState.value
        engine.configure(mode = state.mode, wallMode = wallMode, speedPreset = state.speedPreset)
        renderer.snapshot = engine.snapshot(1f)
        _uiState.update { it.copy(wallMode = wallMode) }
        viewModelScope.launch {
            repository.saveSettings(state.mode, wallMode, state.speedPreset)
        }
    }

    fun selectSpeed(speedPreset: SpeedPreset) {
        audio.playUiClick()
        val state = _uiState.value
        engine.configure(mode = state.mode, wallMode = state.wallMode, speedPreset = speedPreset)
        _uiState.update { it.copy(speedPreset = speedPreset) }
        viewModelScope.launch {
            repository.saveSettings(state.mode, state.wallMode, speedPreset)
        }
    }

    fun startGame() {
        audio.playUiClick()
        val state = _uiState.value
        engine.reset(
            mode = state.mode,
            wallMode = state.wallMode,
            speedPreset = state.speedPreset,
            startPlaying = true,
        )
        renderer.snapshot = engine.snapshot(0f)
        syncUiFromEngine()
        startLoop()
    }

    fun pauseGame() {
        if (engine.phase != GamePhase.PLAYING) return
        audio.playUiClick()
        engine.setPhase(GamePhase.PAUSED)
        gameLoopJob?.cancel()
        syncUiFromEngine()
    }

    fun resumeGame() {
        if (engine.phase != GamePhase.PAUSED) return
        audio.playUiClick()
        engine.setPhase(GamePhase.PLAYING)
        syncUiFromEngine()
        startLoop()
    }

    fun openMenu() {
        audio.playUiClick()
        gameLoopJob?.cancel()
        val state = _uiState.value
        engine.reset(
            mode = state.mode,
            wallMode = state.wallMode,
            speedPreset = state.speedPreset,
            startPlaying = false,
        )
        renderer.snapshot = engine.snapshot(1f)
        syncUiFromEngine()
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        audio.isMuted = nextMuted
        if (!nextMuted) audio.playUiClick()
        _uiState.update { it.copy(isMuted = nextMuted) }
        viewModelScope.launch {
            repository.setMuted(nextMuted)
        }
    }

    fun cycleCameraPreset() {
        audio.playUiClick()
        val presets = CameraPreset.entries
        val nextIndex = (presets.indexOf(_uiState.value.cameraPreset) + 1) % presets.size
        val nextPreset = presets[nextIndex]
        renderer.applyCameraPreset(nextPreset)
        _uiState.update { it.copy(cameraPreset = nextPreset) }
    }

    fun onScreenMove(move: ScreenMove) {
        if (engine.enqueueScreenMove(move, currentCameraYawDeg)) {
            audio.playTurn()
        }
    }

    fun handleHardwareKeyDown(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> {
                onScreenMove(ScreenMove.UP); true
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                onScreenMove(ScreenMove.DOWN); true
            }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
                onScreenMove(ScreenMove.LEFT); true
            }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                onScreenMove(ScreenMove.RIGHT); true
            }
            KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_SPACE -> {
                onScreenMove(ScreenMove.ELEVATE_UP); true
            }
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT, KeyEvent.KEYCODE_Z -> {
                onScreenMove(ScreenMove.ELEVATE_DOWN); true
            }
            KeyEvent.KEYCODE_C -> {
                cycleCameraPreset(); true
            }
            KeyEvent.KEYCODE_P -> {
                when (engine.phase) {
                    GamePhase.PLAYING -> pauseGame()
                    GamePhase.PAUSED -> resumeGame()
                    else -> Unit
                }
                true
            }
            else -> false
        }
    }

    private fun startLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastTimeMs = System.currentTimeMillis()
            var accumMs = 0L

            while (engine.phase == GamePhase.PLAYING) {
                delay(16L)
                if (engine.phase != GamePhase.PLAYING) break

                val nowMs = System.currentTimeMillis()
                val dtMs = (nowMs - lastTimeMs).coerceIn(1L, 80L)
                lastTimeMs = nowMs

                engine.updateTimers(dtMs / 1000f)
                accumMs += dtMs

                val intervalMs = engine.currentTickIntervalMs()
                while (accumMs >= intervalMs && engine.phase == GamePhase.PLAYING) {
                    accumMs -= intervalMs
                    val outcome = engine.advanceTick()

                    outcome.burst?.let { renderer.enqueueBurst(it) }
                    when {
                        outcome.crashed -> {
                            audio.playCrash()
                            checkAndSaveHighScore()
                        }
                        outcome.ateBonus -> {
                            audio.playBonus()
                            checkAndSaveHighScore()
                        }
                        outcome.ateFood -> {
                            audio.playEat()
                            checkAndSaveHighScore()
                        }
                    }
                }

                val progress = if (engine.phase == GamePhase.PLAYING) {
                    (accumMs.toFloat() / engine.currentTickIntervalMs().toFloat()).coerceIn(0f, 1f)
                } else {
                    1f
                }
                renderer.snapshot = engine.snapshot(progress)
                syncUiFromEngine()
            }
        }
    }

    private fun checkAndSaveHighScore() {
        val score = engine.score
        val mode = engine.mode
        val prevBest = if (mode == GameMode.ARENA) _uiState.value.highScoreArena else _uiState.value.highScoreCube
        if (score > prevBest) {
            engine.markNewRecord()
            _uiState.update {
                if (mode == GameMode.ARENA) it.copy(highScoreArena = score) else it.copy(highScoreCube = score)
            }
            viewModelScope.launch {
                repository.saveHighScore(mode, score)
            }
        }
    }

    private fun syncUiFromEngine() {
        _uiState.update {
            it.copy(
                mode = engine.mode,
                wallMode = engine.wallMode,
                speedPreset = engine.speedPreset,
                phase = engine.phase,
                score = engine.score,
                speedMultiplier = engine.speedMultiplier(),
                headY = engine.segments.firstOrNull()?.y ?: 0,
                bonusCrystal = engine.bonusCrystal,
                isNewRecord = engine.isNewRecord,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        audio.release()
    }
}
