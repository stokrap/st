package com.example

import com.example.game.Direction
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.ScreenMove
import com.example.game.SnakeEngine
import com.example.game.SpeedPreset
import com.example.game.WallMode
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnakeEngineTest {

    @Test
    fun arenaMode_initializesWith16x16AndFourSegments() {
        val engine = SnakeEngine(Random(1))
        engine.reset(mode = GameMode.ARENA, wallMode = WallMode.SOLID, speedPreset = SpeedPreset.NORMAL)

        assertEquals(GameMode.ARENA, engine.mode)
        assertEquals(16, engine.mode.sizeX)
        assertEquals(16, engine.mode.sizeZ)
        assertEquals(4, engine.segments.size)
        assertEquals(GamePhase.PLAYING, engine.phase)
    }

    @Test
    fun inputBuffer_preventsAccidental180ReversalAcrossRapidInputs() {
        val engine = SnakeEngine(Random(2))
        engine.reset(mode = GameMode.ARENA, wallMode = WallMode.SOLID, speedPreset = SpeedPreset.NORMAL)
        // Snake starts moving +X
        assertEquals(Direction.POS_X, engine.currentDirection)

        // Direct reversal -X is rejected
        assertFalse(engine.enqueueDirection(Direction.NEG_X))

        // Rapid +Z then -X is queued safely and executes over two ticks
        assertTrue(engine.enqueueDirection(Direction.POS_Z))
        assertTrue(engine.enqueueDirection(Direction.NEG_X))

        val tick1 = engine.advanceTick()
        assertFalse(tick1.crashed)
        assertEquals(Direction.POS_Z, engine.currentDirection)

        val tick2 = engine.advanceTick()
        assertFalse(tick2.crashed)
        assertEquals(Direction.NEG_X, engine.currentDirection)
    }

    @Test
    fun solidWalls_endGameWhileTeleportWrapsAround() {
        val engineSolid = SnakeEngine(Random(3))
        engineSolid.reset(mode = GameMode.ARENA, wallMode = WallMode.SOLID, speedPreset = SpeedPreset.NORMAL)
        // Start head is at x=8 moving +X; 8 steps hits x=16 (out of bounds)
        repeat(7) {
            val out = engineSolid.advanceTick()
            assertFalse(out.crashed)
        }
        val crashOutcome = engineSolid.advanceTick()
        assertTrue(crashOutcome.crashed)
        assertEquals(GamePhase.GAME_OVER, engineSolid.phase)

        val engineTeleport = SnakeEngine(Random(3))
        engineTeleport.reset(mode = GameMode.ARENA, wallMode = WallMode.TELEPORT, speedPreset = SpeedPreset.NORMAL)
        repeat(8) {
            val out = engineTeleport.advanceTick()
            assertFalse(out.crashed)
        }
        assertEquals(GamePhase.PLAYING, engineTeleport.phase)
        assertEquals(0, engineTeleport.segments.first().x)
    }

    @Test
    fun cube3D_supportsElevationAndCameraRelativeMapping() {
        val engine = SnakeEngine(Random(4))
        engine.reset(mode = GameMode.CUBE_3D, wallMode = WallMode.SOLID, speedPreset = SpeedPreset.NORMAL)

        assertEquals(10, engine.mode.sizeY)
        val startY = engine.segments.first().y

        assertTrue(engine.enqueueScreenMove(ScreenMove.ELEVATE_UP, cameraYawDeg = 0f))
        engine.advanceTick()
        assertEquals(startY + 1, engine.segments.first().y)

        // At yaw = 90 degrees, camera looks toward -X, so ScreenMove.UP maps to NEG_X
        assertEquals(Direction.NEG_X, engine.mapScreenMoveToDirection(ScreenMove.UP, cameraYawDeg = 90f))
        assertEquals(Direction.NEG_Z, engine.mapScreenMoveToDirection(ScreenMove.RIGHT, cameraYawDeg = 90f))
    }
}
