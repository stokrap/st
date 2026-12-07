package com.example.render

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.BurstEvent
import com.example.game.BurstKind
import com.example.game.CameraPreset
import com.example.game.GameMode
import com.example.game.GridPos
import com.example.game.SnakeSnapshot
import com.example.game.WallMode
import com.example.game.shouldInterpolateSegment
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class SnakeGLRenderer(
    private val onCameraYawChanged: (Float) -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile
    var snapshot: SnakeSnapshot = SnakeSnapshot()

    private val pendingBursts = ConcurrentLinkedQueue<BurstEvent>()
    private val particles = ArrayList<Particle3D>(128)

    @Volatile
    private var targetYawDeg: Float = CameraPreset.ISOMETRIC.yawDeg

    @Volatile
    private var targetPitchDeg: Float = CameraPreset.ISOMETRIC.pitchDeg

    @Volatile
    private var targetZoom: Float = CameraPreset.ISOMETRIC.zoomFactor

    private var currentYawDeg: Float = CameraPreset.ISOMETRIC.yawDeg
    private var currentPitchDeg: Float = CameraPreset.ISOMETRIC.pitchDeg
    private var currentZoom: Float = CameraPreset.ISOMETRIC.zoomFactor

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var litProgram = 0
    private var flatProgram = 0

    // Lit shader handles
    private var litPosHandle = 0
    private var litNormalHandle = 0
    private var litMvpHandle = 0
    private var litModelHandle = 0
    private var litColorHandle = 0
    private var litEmissiveHandle = 0

    // Flat shader handles
    private var flatPosHandle = 0
    private var flatMvpHandle = 0
    private var flatColorHandle = 0
    private var flatPointSizeHandle = 0

    private lateinit var cubeVertexBuffer: FloatBuffer
    private lateinit var cubeIndexBuffer: ShortBuffer
    private lateinit var octaVertexBuffer: FloatBuffer
    private lateinit var starVertexBuffer: FloatBuffer
    private var starCount = 0

    // Reusable dynamic line buffer (max 2000 floats = ~333 lines)
    private val lineFloats = FloatArray(4096)
    private var lineFloatCount = 0
    private val lineBuffer: FloatBuffer = ByteBuffer.allocateDirect(4096 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    private var lastFrameNs = System.nanoTime()
    private var elapsedTime = 0f

    fun applyCameraPreset(preset: CameraPreset) {
        targetYawDeg = normalizeDegNear(preset.yawDeg, targetYawDeg)
        targetPitchDeg = preset.pitchDeg
        targetZoom = preset.zoomFactor
    }

    fun orbitBy(deltaX: Float, deltaY: Float) {
        targetYawDeg -= deltaX * 0.35f
        targetPitchDeg = (targetPitchDeg + deltaY * 0.28f).coerceIn(12f, 82f)
    }

    fun zoomBy(scaleFactor: Float) {
        if (scaleFactor > 0.01f) {
            targetZoom = (targetZoom / scaleFactor).coerceIn(0.55f, 1.85f)
        }
    }

    fun enqueueBurst(event: BurstEvent) {
        pendingBursts.add(event)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.027f, 0.043f, 0.078f, 1.0f) // #070B14
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        litProgram = createProgram(LIT_VERTEX_SHADER, LIT_FRAGMENT_SHADER)
        litPosHandle = GLES20.glGetAttribLocation(litProgram, "aPosition")
        litNormalHandle = GLES20.glGetAttribLocation(litProgram, "aNormal")
        litMvpHandle = GLES20.glGetUniformLocation(litProgram, "uMvpMatrix")
        litModelHandle = GLES20.glGetUniformLocation(litProgram, "uModelMatrix")
        litColorHandle = GLES20.glGetUniformLocation(litProgram, "uColor")
        litEmissiveHandle = GLES20.glGetUniformLocation(litProgram, "uEmissive")

        flatProgram = createProgram(FLAT_VERTEX_SHADER, FLAT_FRAGMENT_SHADER)
        flatPosHandle = GLES20.glGetAttribLocation(flatProgram, "aPosition")
        flatMvpHandle = GLES20.glGetUniformLocation(flatProgram, "uMvpMatrix")
        flatColorHandle = GLES20.glGetUniformLocation(flatProgram, "uColor")
        flatPointSizeHandle = GLES20.glGetUniformLocation(flatProgram, "uPointSize")

        buildCubeGeometry()
        buildOctahedronGeometry()
        buildStarfield()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / max(1, height).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.5f, 160f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs
        elapsedTime += dt

        // Smooth camera interpolation
        val camLerp = (dt * 10f).coerceIn(0f, 1f)
        currentYawDeg += (targetYawDeg - currentYawDeg) * camLerp
        currentPitchDeg += (targetPitchDeg - currentPitchDeg) * camLerp
        currentZoom += (targetZoom - currentZoom) * camLerp
        onCameraYawChanged(currentYawDeg)

        val snap = snapshot
        val mode = snap.mode

        // Consume burst events
        while (true) {
            val ev = pendingBursts.poll() ?: break
            spawnBurstParticles(ev, mode)
        }
        updateParticles(dt)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Setup camera view matrix
        val baseDist = if (mode == GameMode.ARENA) 23.5f else 19.5f
        val dist = baseDist * currentZoom
        val targetY = if (mode == GameMode.ARENA) -1.1f else (mode.sizeY * 0.42f)
        val yawRad = currentYawDeg * (PI / 180.0)
        val pitchRad = currentPitchDeg * (PI / 180.0)

        val eyeX = (dist * cos(pitchRad) * sin(yawRad)).toFloat()
        val eyeY = targetY + (dist * sin(pitchRad)).toFloat()
        val eyeZ = (dist * cos(pitchRad) * cos(yawRad)).toFloat()

        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX, eyeY, eyeZ,
            0f, targetY, 0f,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Starfield
        drawStars()

        // 2. Arena / Cube floor slab
        drawFloorBase(mode)

        // 3. Grid lines, Cube 3D bounding box, and Y-projection guides
        drawGridAndGuides(snap)

        // 4. Snake segments (interpolated)
        drawSnake(snap)

        // 5. Food & Golden Bonus Crystal
        drawFoodAndBonus(snap)

        // 6. 3D Particles
        drawParticles()
    }

    private fun drawStars() {
        GLES20.glUseProgram(flatProgram)
        GLES20.glDepthMask(false)
        GLES20.glUniformMatrix4fv(flatMvpHandle, 1, false, vpMatrix, 0)
        GLES20.glUniform4f(flatColorHandle, 0.55f, 0.78f, 1.0f, 0.45f)
        GLES20.glUniform1f(flatPointSizeHandle, 3.0f)

        starVertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(flatPosHandle)
        GLES20.glVertexAttribPointer(flatPosHandle, 3, GLES20.GL_FLOAT, false, 0, starVertexBuffer)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starCount)
        GLES20.glDisableVertexAttribArray(flatPosHandle)
        GLES20.glDepthMask(true)
    }

    private fun drawFloorBase(mode: GameMode) {
        GLES20.glUseProgram(litProgram)
        val w = mode.sizeX.toFloat()
        val d = mode.sizeZ.toFloat()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, -0.14f, 0f)
        Matrix.scaleM(modelMatrix, 0, w + 0.35f, 0.24f, d + 0.35f)
        drawCubeMesh(
            r = 0.045f, g = 0.072f, b = 0.135f, a = 0.92f,
            emissive = 0.05f,
        )
    }

    private fun drawGridAndGuides(snap: SnakeSnapshot) {
        lineFloatCount = 0
        val mode = snap.mode
        val halfX = mode.sizeX / 2f
        val halfZ = mode.sizeZ / 2f

        // Floor grid lines (y = 0.01f)
        val gridY = 0.01f
        for (i in 0..mode.sizeX) {
            val x = i - halfX
            addLine(x, gridY, -halfZ, x, gridY, halfZ)
        }
        for (k in 0..mode.sizeZ) {
            val z = k - halfZ
            addLine(-halfX, gridY, z, halfX, gridY, z)
        }
        flushLines(0.22f, 0.46f, 0.78f, 0.32f, lineWidth = 1.5f)

        // Outer border frame (colored by wall mode: crimson/cyan for solid vs violet/cyan for teleport)
        val borderY = 0.04f
        addRectXZ(-halfX, halfX, -halfZ, halfZ, borderY)
        if (mode == GameMode.CUBE_3D) {
            val topY = mode.sizeY.toFloat()
            addRectXZ(-halfX, halfX, -halfZ, halfZ, topY)
            addLine(-halfX, 0f, -halfZ, -halfX, topY, -halfZ)
            addLine(halfX, 0f, -halfZ, halfX, topY, -halfZ)
            addLine(halfX, 0f, halfZ, halfX, topY, halfZ)
            addLine(-halfX, 0f, halfZ, -halfX, topY, halfZ)
        }
        if (snap.wallMode == WallMode.SOLID) {
            flushLines(0.0f, 0.85f, 0.96f, 0.82f, lineWidth = 3.0f)
        } else {
            flushLines(0.68f, 0.45f, 1.0f, 0.78f, lineWidth = 2.5f)
        }

        // Cube 3D projection guides: vertical drop-lines & floor reticles + current head Y layer border
        if (mode == GameMode.CUBE_3D && snap.segments.isNotEmpty()) {
            val headPos = interpolatedPos(
                curr = snap.segments.first(),
                prev = snap.previousSegments.firstOrNull() ?: snap.segments.first(),
                progress = snap.tickProgress,
                mode = mode,
            )
            // Faint horizontal Y-layer outline at snake head height
            addRectXZ(-halfX, halfX, -halfZ, halfZ, headPos.y)
            flushLines(0.0f, 0.96f, 0.63f, 0.25f, lineWidth = 1.5f)

            // Head vertical projection line + floor ring
            addLine(headPos.x, headPos.y, headPos.z, headPos.x, 0.03f, headPos.z)
            addRectXZ(headPos.x - 0.44f, headPos.x + 0.44f, headPos.z - 0.44f, headPos.z + 0.44f, 0.03f)
            flushLines(0.0f, 0.96f, 0.63f, 0.80f, lineWidth = 2.5f)

            // Food vertical projection line + floor ring
            val fx = gridToWorldX(snap.food.x, mode)
            val fy = gridToWorldY(snap.food.y)
            val fz = gridToWorldZ(snap.food.z, mode)
            addLine(fx, fy, fz, fx, 0.03f, fz)
            addRectXZ(fx - 0.40f, fx + 0.40f, fz - 0.40f, fz + 0.40f, 0.03f)
            flushLines(1.0f, 0.30f, 0.43f, 0.82f, lineWidth = 2.2f)

            // Bonus Crystal projection line + floor ring
            snap.bonusCrystal?.let { bonus ->
                val bx = gridToWorldX(bonus.pos.x, mode)
                val by = gridToWorldY(bonus.pos.y)
                val bz = gridToWorldZ(bonus.pos.z, mode)
                addLine(bx, by, bz, bx, 0.03f, bz)
                addRectXZ(bx - 0.46f, bx + 0.46f, bz - 0.46f, bz + 0.46f, 0.03f)
                flushLines(1.0f, 0.82f, 0.40f, 0.88f, lineWidth = 2.4f)
            }
        }
    }

    private fun drawSnake(snap: SnakeSnapshot) {
        val segments = snap.segments
        if (segments.isEmpty()) return
        GLES20.glUseProgram(litProgram)

        val count = segments.size
        for (i in count - 1 downTo 0) {
            val curr = segments[i]
            val prev = snap.previousSegments.getOrNull(i)
                ?: snap.previousSegments.lastOrNull()
                ?: curr
            val world = interpolatedPos(curr, prev, snap.tickProgress, snap.mode)

            val t = if (count <= 1) 0f else i.toFloat() / (count - 1).toFloat()
            val scale = if (i == 0) {
                0.90f
            } else {
                0.84f - t * 0.24f
            }

            // Neon gradient from Emerald (#00F5A0) -> Cyan (#00D9F5) -> Electric Blue (#2563EB)
            val r: Float
            val g: Float
            val b: Float
            if (i == 0) {
                r = 0.05f; g = 0.98f; b = 0.65f
            } else if (t < 0.5f) {
                val u = t * 2f
                r = 0.0f
                g = 0.96f - u * 0.11f
                b = 0.63f + u * 0.33f
            } else {
                val u = (t - 0.5f) * 2f
                r = u * 0.15f
                g = 0.85f - u * 0.46f
                b = 0.96f - u * 0.04f
            }

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, world.x, world.y, world.z)
            Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
            drawCubeMesh(
                r = r, g = g, b = b, a = 1.0f,
                emissive = if (i == 0) 0.35f else 0.18f,
            )

            // Draw subtle glowing eyes on the head facing direction
            if (i == 0) {
                drawHeadEyes(world, snap.direction.dx, snap.direction.dy, snap.direction.dz)
            }
        }
    }

    private fun drawHeadEyes(headWorld: Vec3, dx: Int, dy: Int, dz: Int) {
        val fwdX = dx.toFloat()
        val fwdY = dy.toFloat()
        val fwdZ = dz.toFloat()

        // Perpendicular offset for left/right eye
        val sideX: Float
        val sideY: Float
        val sideZ: Float
        if (dy != 0) {
            sideX = 1f; sideY = 0f; sideZ = 0f
        } else {
            sideX = -fwdZ; sideY = 0f; sideZ = fwdX
        }
        val upOffset = if (dy != 0) 0f else 0.18f

        for (sign in intArrayOf(-1, 1)) {
            val ex = headWorld.x + fwdX * 0.42f + sideX * (0.20f * sign)
            val ey = headWorld.y + fwdY * 0.42f + upOffset + sideY * (0.20f * sign)
            val ez = headWorld.z + fwdZ * 0.42f + sideZ * (0.20f * sign)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ex, ey, ez)
            Matrix.scaleM(modelMatrix, 0, 0.16f, 0.16f, 0.16f)
            drawCubeMesh(r = 0.04f, g = 0.06f, b = 0.12f, a = 1.0f, emissive = 0.0f)
        }
    }

    private fun drawFoodAndBonus(snap: SnakeSnapshot) {
        GLES20.glUseProgram(litProgram)
        val mode = snap.mode

        // Standard Food: spinning, pulsing coral-crimson gem
        val fx = gridToWorldX(snap.food.x, mode)
        val fy = gridToWorldY(snap.food.y) + sin(elapsedTime * 3.4f) * 0.10f
        val fz = gridToWorldZ(snap.food.z, mode)
        val fScale = 0.44f + sin(elapsedTime * 5.0f) * 0.04f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, fx, fy, fz)
        Matrix.rotateM(modelMatrix, 0, elapsedTime * 85f, 0.3f, 1f, 0.2f)
        Matrix.scaleM(modelMatrix, 0, fScale, fScale * 1.25f, fScale)
        drawOctahedronMesh(r = 1.0f, g = 0.30f, b = 0.43f, a = 1.0f, emissive = 0.42f)

        // Bonus Golden Crystal
        snap.bonusCrystal?.let { bonus ->
            val bx = gridToWorldX(bonus.pos.x, mode)
            val by = gridToWorldY(bonus.pos.y) + sin(elapsedTime * 4.5f) * 0.14f
            val bz = gridToWorldZ(bonus.pos.z, mode)
            val pulse = if (bonus.remainingSeconds < 2.5f) {
                0.52f + sin(elapsedTime * 16f) * 0.10f
            } else {
                0.55f + sin(elapsedTime * 6f) * 0.05f
            }

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bx, by, bz)
            Matrix.rotateM(modelMatrix, 0, elapsedTime * 140f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, pulse, pulse * 1.45f, pulse)
            drawOctahedronMesh(r = 1.0f, g = 0.82f, b = 0.35f, a = 1.0f, emissive = 0.55f)
        }
    }

    private fun drawParticles() {
        if (particles.isEmpty()) return
        GLES20.glUseProgram(litProgram)
        for (i in 0 until particles.size) {
            val p = particles[i]
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val s = p.size * (0.4f + 0.6f * alpha)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.rotateM(modelMatrix, 0, p.spin * elapsedTime, 1f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            drawCubeMesh(r = p.r, g = p.g, b = p.b, a = alpha, emissive = 0.55f)
        }
    }

    private fun spawnBurstParticles(event: BurstEvent, mode: GameMode) {
        val wx = gridToWorldX(event.pos.x, mode)
        val wy = gridToWorldY(event.pos.y)
        val wz = gridToWorldZ(event.pos.z, mode)

        val count = when (event.kind) {
            BurstKind.FOOD -> 18
            BurstKind.BONUS -> 28
            BurstKind.CRASH -> 36
        }

        for (i in 0 until count) {
            val theta = Random.nextFloat() * 2f * PI.toFloat()
            val phi = (Random.nextFloat() - 0.3f) * PI.toFloat()
            val speed = 2.5f + Random.nextFloat() * 5.2f
            val vx = cos(theta) * cos(phi) * speed
            val vy = (sin(phi) * speed) + 1.8f
            val vz = sin(theta) * cos(phi) * speed

            val (r, g, b) = when (event.kind) {
                BurstKind.FOOD -> if (i % 2 == 0) Triple(0.0f, 0.96f, 0.63f) else Triple(0.0f, 0.85f, 0.96f)
                BurstKind.BONUS -> Triple(1.0f, 0.82f, 0.35f)
                BurstKind.CRASH -> if (i % 2 == 0) Triple(1.0f, 0.30f, 0.43f) else Triple(1.0f, 0.62f, 0.11f)
            }
            val maxLife = 0.45f + Random.nextFloat() * 0.40f
            particles.add(
                Particle3D(
                    x = wx,
                    y = wy,
                    z = wz,
                    vx = vx,
                    vy = vy,
                    vz = vz,
                    r = r,
                    g = g,
                    b = b,
                    life = maxLife,
                    maxLife = maxLife,
                    size = 0.16f + Random.nextFloat() * 0.14f,
                    spin = 120f + Random.nextFloat() * 240f,
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        var i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            p.life -= dt
            if (p.life <= 0f) {
                particles.removeAt(i)
            } else {
                p.vy -= 7.5f * dt
                p.vx *= 0.97f
                p.vz *= 0.97f
                p.x += p.vx * dt
                p.y = max(0.06f, p.y + p.vy * dt)
                p.z += p.vz * dt
            }
            i--
        }
    }

    private fun drawCubeMesh(r: Float, g: Float, b: Float, a: Float, emissive: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(litMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(litModelHandle, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(litColorHandle, r, g, b, a)
        GLES20.glUniform1f(litEmissiveHandle, emissive)

        cubeVertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(litPosHandle)
        GLES20.glVertexAttribPointer(litPosHandle, 3, GLES20.GL_FLOAT, false, 24, cubeVertexBuffer)

        cubeVertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(litNormalHandle)
        GLES20.glVertexAttribPointer(litNormalHandle, 3, GLES20.GL_FLOAT, false, 24, cubeVertexBuffer)

        cubeIndexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, 36, GLES20.GL_UNSIGNED_SHORT, cubeIndexBuffer)

        GLES20.glDisableVertexAttribArray(litPosHandle)
        GLES20.glDisableVertexAttribArray(litNormalHandle)
    }

    private fun drawOctahedronMesh(r: Float, g: Float, b: Float, a: Float, emissive: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(litMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(litModelHandle, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(litColorHandle, r, g, b, a)
        GLES20.glUniform1f(litEmissiveHandle, emissive)

        octaVertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(litPosHandle)
        GLES20.glVertexAttribPointer(litPosHandle, 3, GLES20.GL_FLOAT, false, 24, octaVertexBuffer)

        octaVertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(litNormalHandle)
        GLES20.glVertexAttribPointer(litNormalHandle, 3, GLES20.GL_FLOAT, false, 24, octaVertexBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 24)

        GLES20.glDisableVertexAttribArray(litPosHandle)
        GLES20.glDisableVertexAttribArray(litNormalHandle)
    }

    private fun addRectXZ(minX: Float, maxX: Float, minZ: Float, maxZ: Float, y: Float) {
        addLine(minX, y, minZ, maxX, y, minZ)
        addLine(maxX, y, minZ, maxX, y, maxZ)
        addLine(maxX, y, maxZ, minX, y, maxZ)
        addLine(minX, y, maxZ, minX, y, minZ)
    }

    private fun addLine(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float) {
        if (lineFloatCount + 6 > lineFloats.size) return
        lineFloats[lineFloatCount++] = x1
        lineFloats[lineFloatCount++] = y1
        lineFloats[lineFloatCount++] = z1
        lineFloats[lineFloatCount++] = x2
        lineFloats[lineFloatCount++] = y2
        lineFloats[lineFloatCount++] = z2
    }

    private fun flushLines(r: Float, g: Float, b: Float, a: Float, lineWidth: Float) {
        if (lineFloatCount == 0) return
        GLES20.glUseProgram(flatProgram)
        GLES20.glLineWidth(lineWidth)
        GLES20.glUniformMatrix4fv(flatMvpHandle, 1, false, vpMatrix, 0)
        GLES20.glUniform4f(flatColorHandle, r, g, b, a)
        GLES20.glUniform1f(flatPointSizeHandle, 1.0f)

        lineBuffer.clear()
        lineBuffer.put(lineFloats, 0, lineFloatCount)
        lineBuffer.flip()

        GLES20.glEnableVertexAttribArray(flatPosHandle)
        GLES20.glVertexAttribPointer(flatPosHandle, 3, GLES20.GL_FLOAT, false, 0, lineBuffer)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, lineFloatCount / 3)
        GLES20.glDisableVertexAttribArray(flatPosHandle)

        lineFloatCount = 0
    }

    private fun interpolatedPos(
        curr: GridPos,
        prev: GridPos,
        progress: Float,
        mode: GameMode,
    ): Vec3 {
        val p = if (shouldInterpolateSegment(curr, prev)) progress else 1f
        val gx = prev.x + (curr.x - prev.x) * p
        val gy = prev.y + (curr.y - prev.y) * p
        val gz = prev.z + (curr.z - prev.z) * p
        return Vec3(
            x = gx - (mode.sizeX - 1) / 2f,
            y = gy + 0.5f,
            z = gz - (mode.sizeZ - 1) / 2f,
        )
    }

    private fun gridToWorldX(gx: Int, mode: GameMode): Float = gx - (mode.sizeX - 1) / 2f
    private fun gridToWorldY(gy: Int): Float = gy + 0.5f
    private fun gridToWorldZ(gz: Int, mode: GameMode): Float = gz - (mode.sizeZ - 1) / 2f

    private fun normalizeDegNear(target: Float, current: Float): Float {
        var result = target
        while (result - current > 180f) result -= 360f
        while (result - current < -180f) result += 360f
        return result
    }

    private fun buildCubeGeometry() {
        // 24 vertices (4 per face) with positions + face normals
        val h = 0.5f
        val vertices = floatArrayOf(
            // Front (+Z)
            -h, -h,  h,  0f,  0f,  1f,
             h, -h,  h,  0f,  0f,  1f,
             h,  h,  h,  0f,  0f,  1f,
            -h,  h,  h,  0f,  0f,  1f,
            // Back (-Z)
             h, -h, -h,  0f,  0f, -1f,
            -h, -h, -h,  0f,  0f, -1f,
            -h,  h, -h,  0f,  0f, -1f,
             h,  h, -h,  0f,  0f, -1f,
            // Top (+Y)
            -h,  h,  h,  0f,  1f,  0f,
             h,  h,  h,  0f,  1f,  0f,
             h,  h, -h,  0f,  1f,  0f,
            -h,  h, -h,  0f,  1f,  0f,
            // Bottom (-Y)
            -h, -h, -h,  0f, -1f,  0f,
             h, -h, -h,  0f, -1f,  0f,
             h, -h,  h,  0f, -1f,  0f,
            -h, -h,  h,  0f, -1f,  0f,
            // Right (+X)
             h, -h,  h,  1f,  0f,  0f,
             h, -h, -h,  1f,  0f,  0f,
             h,  h, -h,  1f,  0f,  0f,
             h,  h,  h,  1f,  0f,  0f,
            // Left (-X)
            -h, -h, -h, -1f,  0f,  0f,
            -h, -h,  h, -1f,  0f,  0f,
            -h,  h,  h, -1f,  0f,  0f,
            -h,  h, -h, -1f,  0f,  0f,
        )
        val indices = shortArrayOf(
            0, 1, 2, 0, 2, 3,
            4, 5, 6, 4, 6, 7,
            8, 9, 10, 8, 10, 11,
            12, 13, 14, 12, 14, 15,
            16, 17, 18, 16, 18, 19,
            20, 21, 22, 20, 22, 23,
        )
        cubeVertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(vertices)
                position(0)
            }
        cubeIndexBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(indices)
                position(0)
            }
    }

    private fun buildOctahedronGeometry() {
        val top = floatArrayOf(0f, 0.7f, 0f)
        val bot = floatArrayOf(0f, -0.7f, 0f)
        val p0 = floatArrayOf(0f, 0f, 0.7f)
        val p1 = floatArrayOf(0.7f, 0f, 0f)
        val p2 = floatArrayOf(0f, 0f, -0.7f)
        val p3 = floatArrayOf(-0.7f, 0f, 0f)

        val tris = arrayOf(
            arrayOf(top, p0, p1),
            arrayOf(top, p1, p2),
            arrayOf(top, p2, p3),
            arrayOf(top, p3, p0),
            arrayOf(bot, p1, p0),
            arrayOf(bot, p2, p1),
            arrayOf(bot, p3, p2),
            arrayOf(bot, p0, p3),
        )
        val data = FloatArray(8 * 3 * 6)
        var idx = 0
        for (tri in tris) {
            val a = tri[0]; val b = tri[1]; val c = tri[2]
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
            val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
            nx /= len; ny /= len; nz /= len
            for (v in tri) {
                data[idx++] = v[0]; data[idx++] = v[1]; data[idx++] = v[2]
                data[idx++] = nx; data[idx++] = ny; data[idx++] = nz
            }
        }
        octaVertexBuffer = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(data)
                position(0)
            }
    }

    private fun buildStarfield() {
        starCount = 180
        val data = FloatArray(starCount * 3)
        val rng = Random(42)
        for (i in 0 until starCount) {
            val theta = rng.nextFloat() * 2f * PI.toFloat()
            val phi = (rng.nextFloat() - 0.5f) * PI.toFloat()
            val r = 48f + rng.nextFloat() * 34f
            data[i * 3] = r * cos(phi) * cos(theta)
            data[i * 3 + 1] = r * sin(phi) + 4f
            data[i * 3 + 2] = r * cos(phi) * sin(theta)
        }
        starVertexBuffer = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(data)
                position(0)
            }
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        return shader
    }

    private data class Vec3(val x: Float, val y: Float, val z: Float)

    private class Particle3D(
        var x: Float,
        var y: Float,
        var z: Float,
        var vx: Float,
        var vy: Float,
        var vz: Float,
        val r: Float,
        val g: Float,
        val b: Float,
        var life: Float,
        val maxLife: Float,
        val size: Float,
        val spin: Float,
    )

    private companion object {
        const val LIT_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vNormal;
            void main() {
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
                mat3 normalMat = mat3(
                    uModelMatrix[0].xyz,
                    uModelMatrix[1].xyz,
                    uModelMatrix[2].xyz
                );
                vNormal = normalize(normalMat * aNormal);
            }
        """

        const val LIT_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uEmissive;
            varying vec3 vNormal;
            void main() {
                vec3 n = normalize(vNormal);
                vec3 keyLight = normalize(vec3(0.55, 0.88, 0.45));
                vec3 fillLight = normalize(vec3(-0.6, 0.3, -0.7));
                float diffKey = max(dot(n, keyLight), 0.0);
                float diffFill = max(dot(n, fillLight), 0.0) * 0.35;
                float ambient = 0.28 + uEmissive;
                float intensity = min(1.35, ambient + diffKey * 0.68 + diffFill);
                vec3 shaded = uColor.rgb * intensity + uColor.rgb * (uEmissive * 0.35);
                gl_FragColor = vec4(shaded, uColor.a);
            }
        """

        const val FLAT_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform float uPointSize;
            attribute vec3 aPosition;
            void main() {
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
                gl_PointSize = uPointSize;
            }
        """

        const val FLAT_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """
    }
}
