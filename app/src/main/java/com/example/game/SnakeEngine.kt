package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class SnakeEngine(
    private val random: Random = Random.Default,
) {
    var mode: GameMode = GameMode.ARENA
        private set
    var wallMode: WallMode = WallMode.SOLID
        private set
    var speedPreset: SpeedPreset = SpeedPreset.NORMAL
        private set
    var phase: GamePhase = GamePhase.MENU
        private set

    var segments: List<GridPos> = emptyList()
        private set
    var previousSegments: List<GridPos> = emptyList()
        private set
    var currentDirection: Direction = Direction.POS_X
        private set
    var food: GridPos = GridPos(0, 0, 0)
        private set
    var bonusCrystal: BonusCrystal? = null
        private set

    var score: Int = 0
        private set
    var foodsEaten: Int = 0
        private set
    var isNewRecord: Boolean = false
        private set

    private val inputQueue = ArrayDeque<Direction>(3)
    private var eventCounter = 0L

    init {
        reset(mode = GameMode.ARENA, wallMode = WallMode.SOLID, speedPreset = SpeedPreset.NORMAL, startPlaying = false)
    }

    fun configure(mode: GameMode, wallMode: WallMode, speedPreset: SpeedPreset) {
        val modeChanged = this.mode != mode
        this.wallMode = wallMode
        this.speedPreset = speedPreset
        if (modeChanged && phase == GamePhase.MENU) {
            reset(mode = mode, wallMode = wallMode, speedPreset = speedPreset, startPlaying = false)
        }
    }

    fun reset(
        mode: GameMode = this.mode,
        wallMode: WallMode = this.wallMode,
        speedPreset: SpeedPreset = this.speedPreset,
        startPlaying: Boolean = true,
    ) {
        this.mode = mode
        this.wallMode = wallMode
        this.speedPreset = speedPreset
        this.score = 0
        this.foodsEaten = 0
        this.isNewRecord = false
        this.bonusCrystal = null
        this.inputQueue.clear()

        val startY = if (mode == GameMode.CUBE_3D) mode.sizeY / 2 else 0
        val cx = mode.sizeX / 2
        val cz = mode.sizeZ / 2

        val initialSnake = listOf(
            GridPos(cx, startY, cz),
            GridPos(cx - 1, startY, cz),
            GridPos(cx - 2, startY, cz),
            GridPos(cx - 3, startY, cz),
        )
        segments = initialSnake
        previousSegments = initialSnake
        currentDirection = Direction.POS_X
        food = spawnFreeCell(excluding = initialSnake)
        phase = if (startPlaying) GamePhase.PLAYING else GamePhase.MENU
    }

    fun setPhase(newPhase: GamePhase) {
        phase = newPhase
    }

    fun markNewRecord() {
        isNewRecord = true
    }

    fun currentTickIntervalMs(): Long {
        val base = if (mode == GameMode.ARENA) speedPreset.arenaBaseMs else speedPreset.cubeBaseMs
        val reduction = foodsEaten * 4L
        return max(speedPreset.minMs, base - reduction)
    }

    fun speedMultiplier(): Float {
        val base = if (mode == GameMode.ARENA) speedPreset.arenaBaseMs else speedPreset.cubeBaseMs
        val current = currentTickIntervalMs()
        return (base.toFloat() / current.toFloat())
    }

    fun enqueueScreenMove(move: ScreenMove, cameraYawDeg: Float): Boolean {
        if (phase != GamePhase.PLAYING) return false
        if (mode == GameMode.ARENA && (move == ScreenMove.ELEVATE_UP || move == ScreenMove.ELEVATE_DOWN)) {
            return false
        }
        val dir = mapScreenMoveToDirection(move, cameraYawDeg)
        return enqueueDirection(dir)
    }

    fun enqueueDirection(dir: Direction): Boolean {
        if (phase != GamePhase.PLAYING) return false
        if (mode == GameMode.ARENA && dir.dy != 0) return false
        if (inputQueue.size >= 3) return false

        val referenceDir = inputQueue.lastOrNull() ?: currentDirection
        if (dir == referenceDir || dir.isOpposite(referenceDir)) {
            return false
        }
        inputQueue.addLast(dir)
        return true
    }

    fun mapScreenMoveToDirection(move: ScreenMove, cameraYawDeg: Float): Direction {
        return when (move) {
            ScreenMove.ELEVATE_UP -> Direction.POS_Y
            ScreenMove.ELEVATE_DOWN -> Direction.NEG_Y
            else -> {
                val yawRad = cameraYawDeg * (PI / 180.0)
                val forwardX = -sin(yawRad)
                val forwardZ = -cos(yawRad)
                val rightX = cos(yawRad)
                val rightZ = -sin(yawRad)

                val cardinalForward = if (abs(forwardX) >= abs(forwardZ)) {
                    if (forwardX >= 0.0) Direction.POS_X else Direction.NEG_X
                } else {
                    if (forwardZ >= 0.0) Direction.POS_Z else Direction.NEG_Z
                }

                val cardinalRight = if (abs(rightX) >= abs(rightZ)) {
                    if (rightX >= 0.0) Direction.POS_X else Direction.NEG_X
                } else {
                    if (rightZ >= 0.0) Direction.POS_Z else Direction.NEG_Z
                }

                when (move) {
                    ScreenMove.UP -> cardinalForward
                    ScreenMove.DOWN -> Direction(-cardinalForward.dx, 0, -cardinalForward.dz)
                    ScreenMove.RIGHT -> cardinalRight
                    ScreenMove.LEFT -> Direction(-cardinalRight.dx, 0, -cardinalRight.dz)
                    ScreenMove.ELEVATE_UP -> Direction.POS_Y
                    ScreenMove.ELEVATE_DOWN -> Direction.NEG_Y
                }
            }
        }
    }

    fun updateTimers(deltaSeconds: Float) {
        if (phase != GamePhase.PLAYING) return
        val bonus = bonusCrystal ?: return
        val remaining = bonus.remainingSeconds - deltaSeconds
        bonusCrystal = if (remaining <= 0f) {
            null
        } else {
            bonus.copy(remainingSeconds = remaining)
        }
    }

    fun advanceTick(): TickOutcome {
        if (phase != GamePhase.PLAYING || segments.isEmpty()) {
            return TickOutcome()
        }

        if (inputQueue.isNotEmpty()) {
            currentDirection = inputQueue.removeFirst()
        }

        val head = segments.first()
        var nextHead = head + currentDirection

        if (wallMode == WallMode.TELEPORT) {
            nextHead = GridPos(
                x = Math.floorMod(nextHead.x, mode.sizeX),
                y = Math.floorMod(nextHead.y, mode.sizeY),
                z = Math.floorMod(nextHead.z, mode.sizeZ),
            )
        } else {
            val outOfBounds = nextHead.x !in 0 until mode.sizeX ||
                nextHead.y !in 0 until mode.sizeY ||
                nextHead.z !in 0 until mode.sizeZ
            if (outOfBounds) {
                phase = GamePhase.GAME_OVER
                return TickOutcome(
                    crashed = true,
                    burst = BurstEvent(++eventCounter, head, BurstKind.CRASH),
                )
            }
        }

        val willEatFood = nextHead == food
        val activeBonus = bonusCrystal
        val willEatBonus = activeBonus != null && nextHead == activeBonus.pos

        // Tail vacates its cell unless the snake grows this tick
        val bodyToCheck = if (willEatFood || willEatBonus) segments else segments.dropLast(1)
        if (nextHead in bodyToCheck) {
            phase = GamePhase.GAME_OVER
            return TickOutcome(
                crashed = true,
                burst = BurstEvent(++eventCounter, head, BurstKind.CRASH),
            )
        }

        previousSegments = segments
        val updated = ArrayList<GridPos>(segments.size + 1)
        updated.add(nextHead)
        updated.addAll(if (willEatFood || willEatBonus) segments else segments.dropLast(1))
        segments = updated

        var burst: BurstEvent? = null
        if (willEatFood) {
            foodsEaten += 1
            score += 10
            val occupied = buildSet {
                addAll(segments)
                bonusCrystal?.let { add(it.pos) }
            }
            food = spawnFreeCell(occupied)
            burst = BurstEvent(++eventCounter, nextHead, BurstKind.FOOD)

            if (bonusCrystal == null && foodsEaten % 5 == 0) {
                val bonusPos = spawnFreeCell(occupied + food)
                val duration = if (mode == GameMode.CUBE_3D) 11f else 8f
                bonusCrystal = BonusCrystal(
                    pos = bonusPos,
                    remainingSeconds = duration,
                    totalSeconds = duration,
                    basePoints = 50,
                )
            }
        } else if (willEatBonus && activeBonus != null) {
            val timeBonus = (activeBonus.progress * 30f).toInt()
            score += activeBonus.basePoints + timeBonus
            bonusCrystal = null
            burst = BurstEvent(++eventCounter, nextHead, BurstKind.BONUS)
        }

        return TickOutcome(
            ateFood = willEatFood,
            ateBonus = willEatBonus,
            moved = true,
            burst = burst,
        )
    }

    fun snapshot(tickProgress: Float): SnakeSnapshot {
        return SnakeSnapshot(
            mode = mode,
            wallMode = wallMode,
            phase = phase,
            segments = segments,
            previousSegments = previousSegments,
            direction = currentDirection,
            food = food,
            bonusCrystal = bonusCrystal,
            tickProgress = tickProgress.coerceIn(0f, 1f),
            score = score,
            foodsEaten = foodsEaten,
        )
    }

    private fun spawnFreeCell(excluding: Collection<GridPos>): GridPos {
        val occupied = excluding.toHashSet()
        val totalCells = mode.sizeX * mode.sizeY * mode.sizeZ
        if (occupied.size >= totalCells) {
            return GridPos(0, 0, 0)
        }
        repeat(64) {
            val candidate = GridPos(
                x = random.nextInt(mode.sizeX),
                y = random.nextInt(mode.sizeY),
                z = random.nextInt(mode.sizeZ),
            )
            if (candidate !in occupied) return candidate
        }
        for (y in 0 until mode.sizeY) {
            for (z in 0 until mode.sizeZ) {
                for (x in 0 until mode.sizeX) {
                    val pos = GridPos(x, y, z)
                    if (pos !in occupied) return pos
                }
            }
        }
        return GridPos(0, 0, 0)
    }
}
