package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.GameMode
import com.example.game.SpeedPreset
import com.example.game.WallMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.snakeDataStore: DataStore<Preferences> by preferencesDataStore(name = "snake_3d_prefs")

data class StoredPreferences(
    val highScoreArena: Int = 0,
    val highScoreCube: Int = 0,
    val isMuted: Boolean = false,
    val mode: GameMode = GameMode.ARENA,
    val wallMode: WallMode = WallMode.SOLID,
    val speedPreset: SpeedPreset = SpeedPreset.NORMAL,
)

class GamePreferencesRepository(private val context: Context) {

    val preferencesFlow: Flow<StoredPreferences> = context.snakeDataStore.data.map { prefs ->
        StoredPreferences(
            highScoreArena = prefs[KEY_HIGH_SCORE_ARENA] ?: 0,
            highScoreCube = prefs[KEY_HIGH_SCORE_CUBE] ?: 0,
            isMuted = prefs[KEY_IS_MUTED] ?: false,
            mode = prefs[KEY_MODE]?.let { runCatching { GameMode.valueOf(it) }.getOrNull() } ?: GameMode.ARENA,
            wallMode = prefs[KEY_WALL_MODE]?.let { runCatching { WallMode.valueOf(it) }.getOrNull() } ?: WallMode.SOLID,
            speedPreset = prefs[KEY_SPEED_PRESET]?.let { runCatching { SpeedPreset.valueOf(it) }.getOrNull() } ?: SpeedPreset.NORMAL,
        )
    }

    suspend fun saveHighScore(mode: GameMode, score: Int) {
        context.snakeDataStore.edit { prefs ->
            when (mode) {
                GameMode.ARENA -> {
                    val current = prefs[KEY_HIGH_SCORE_ARENA] ?: 0
                    if (score > current) prefs[KEY_HIGH_SCORE_ARENA] = score
                }
                GameMode.CUBE_3D -> {
                    val current = prefs[KEY_HIGH_SCORE_CUBE] ?: 0
                    if (score > current) prefs[KEY_HIGH_SCORE_CUBE] = score
                }
            }
        }
    }

    suspend fun setMuted(muted: Boolean) {
        context.snakeDataStore.edit { prefs ->
            prefs[KEY_IS_MUTED] = muted
        }
    }

    suspend fun saveSettings(mode: GameMode, wallMode: WallMode, speedPreset: SpeedPreset) {
        context.snakeDataStore.edit { prefs ->
            prefs[KEY_MODE] = mode.name
            prefs[KEY_WALL_MODE] = wallMode.name
            prefs[KEY_SPEED_PRESET] = speedPreset.name
        }
    }

    private companion object {
        val KEY_HIGH_SCORE_ARENA = intPreferencesKey("high_score_arena")
        val KEY_HIGH_SCORE_CUBE = intPreferencesKey("high_score_cube")
        val KEY_IS_MUTED = booleanPreferencesKey("is_muted")
        val KEY_MODE = stringPreferencesKey("mode")
        val KEY_WALL_MODE = stringPreferencesKey("wall_mode")
        val KEY_SPEED_PRESET = stringPreferencesKey("speed_preset")
    }
}
