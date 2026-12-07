package com.example.game

import kotlin.math.abs

enum class GameMode(val sizeX: Int, val sizeY: Int, val sizeZ: Int) {
    ARENA(16, 1, 16),
    CUBE_3D(10, 10, 10),
}

enum class WallMode {
    SOLID,
    TELEPORT,
}

enum class SpeedPreset(val arenaBaseMs: Long, val cubeBaseMs: Long, val minMs: Long) {
    NORMAL(arenaBaseMs = 215L, cubeBaseMs = 265L, minMs = 100L),
    FAST(arenaBaseMs = 165L, cubeBaseMs = 205L, minMs = 82L),
    TURBO(arenaBaseMs = 122L, cubeBaseMs = 155L, minMs = 66L),
}

enum class GamePhase {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER,
}

enum class CameraPreset(val yawDeg: Float, val pitchDeg: Float, val zoomFactor: Float) {
    ISOMETRIC(yawDeg = 38f, pitchDeg = 38f, zoomFactor = 1.0f),
    HIGH(yawDeg = 18f, pitchDeg = 64f, zoomFactor = 1.05f),
    LOW(yawDeg = 45f, pitchDeg = 18f, zoomFactor = 0.92f),
    SIDE(yawDeg = 0f, pitchDeg = 44f, zoomFactor = 1.0f),
}

enum class ScreenMove {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    ELEVATE_UP,
    ELEVATE_DOWN,
}

data class GridPos(val x: Int, val y: Int, val z: Int) {
    operator fun plus(dir: Direction): GridPos = GridPos(x + dir.dx, y + dir.dy, z + dir.dz)
}

data class Direction(val dx: Int, val dy: Int, val dz: Int) {
    fun isOpposite(other: Direction): Boolean =
        dx == -other.dx && dy == -other.dy && dz == -other.dz

    companion object {
        val POS_X = Direction(1, 0, 0)
        val NEG_X = Direction(-1, 0, 0)
        val POS_Y = Direction(0, 1, 0)
        val NEG_Y = Direction(0, -1, 0)
        val POS_Z = Direction(0, 0, 1)
        val NEG_Z = Direction(0, 0, -1)
    }
}

data class BonusCrystal(
    val pos: GridPos,
    val remainingSeconds: Float,
    val totalSeconds: Float,
    val basePoints: Int = 50,
) {
    val progress: Float
        get() = if (totalSeconds > 0f) (remainingSeconds / totalSeconds).coerceIn(0f, 1f) else 0f
}

enum class BurstKind {
    FOOD,
    BONUS,
    CRASH,
}

data class BurstEvent(
    val id: Long,
    val pos: GridPos,
    val kind: BurstKind,
)

data class TickOutcome(
    val ateFood: Boolean = false,
    val ateBonus: Boolean = false,
    val crashed: Boolean = false,
    val moved: Boolean = false,
    val burst: BurstEvent? = null,
)

data class SnakeSnapshot(
    val mode: GameMode = GameMode.ARENA,
    val wallMode: WallMode = WallMode.SOLID,
    val phase: GamePhase = GamePhase.MENU,
    val segments: List<GridPos> = emptyList(),
    val previousSegments: List<GridPos> = emptyList(),
    val direction: Direction = Direction.POS_X,
    val food: GridPos = GridPos(8, 0, 8),
    val bonusCrystal: BonusCrystal? = null,
    val tickProgress: Float = 1f,
    val score: Int = 0,
    val foodsEaten: Int = 0,
)

fun shouldInterpolateSegment(curr: GridPos, prev: GridPos): Boolean {
    return abs(curr.x - prev.x) <= 1 && abs(curr.y - prev.y) <= 1 && abs(curr.z - prev.z) <= 1
}
