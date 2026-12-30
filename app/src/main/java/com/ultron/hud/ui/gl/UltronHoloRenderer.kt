package com.ultron.hud.ui.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.ultron.hud.data.CoreState
import com.ultron.hud.data.UltronMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Volumetric 3D holographic core rendered with OpenGL ES 3.0 & custom GLSL shaders.
 * Layers:
 *  1. 1,600-node Fibonacci neural particle sphere (audio-reactive breathing + radial glow)
 *  2. Inner wireframe geodesic plasma cage (icosahedron)
 *  3. Three counter-rotating 3D gyroscope orbital rings with tick marks
 *  4. Expanding 3D shockwave pulse ring triggered on user tap
 */
class UltronHoloRenderer : GLSurfaceView.Renderer {

    @Volatile var mode: UltronMode = UltronMode.ULTRON
    @Volatile var coreState: CoreState = CoreState.IDLE
    @Volatile var audioAmplitude: Float = 0f
    @Volatile var powerSaveMode: Boolean = false

    @Volatile private var userYaw: Float = 0f
    @Volatile private var userPitch: Float = 0f
    @Volatile private var shockwaveTime: Float = 10f

    private var particleProgram = 0
    private var lineProgram = 0

    private lateinit var spherePoints: FloatBuffer
    private lateinit var sphereSizes: FloatBuffer
    private var sphereCount = 0

    private lateinit var ringBuffers: List<FloatBuffer>
    private lateinit var ringCounts: List<Int>

    private lateinit var cageBuffer: FloatBuffer
    private var cageCount = 0

    private lateinit var shockwaveBuffer: FloatBuffer
    private var shockwaveCount = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var elapsedTime = 0f
    private var lastFrameNs = 0L

    // Smoothed RGB colors
    private var curPrimary = floatArrayOf(0.22f, 0.74f, 0.97f)
    private var curAccent = floatArrayOf(0.94f, 0.27f, 0.27f)
    private var curAmplitude = 0f

    fun addOrbitDelta(dx: Float, dy: Float) {
        userYaw += dx * 0.25f
        userPitch = (userPitch + dy * 0.22f).coerceIn(-55f, 55f)
    }

    fun triggerShockwave() {
        shockwaveTime = 0f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.008f, 0.024f, 0.047f, 1.0f) // #02060C
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)

        particleProgram = createProgram(PARTICLE_VERT, PARTICLE_FRAG)
        lineProgram = createProgram(LINE_VERT, LINE_FRAG)

        buildFibonacciSphere(1600, 1.02f)
        buildGyroRings()
        buildIcosahedronCage(0.56f)
        buildShockwaveRing(96)

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 42f, aspect, 0.5f, 20f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.08f)
        lastFrameNs = now

        if (powerSaveMode) {
            Thread.sleep(50L)
        }

        val speedFactor = when (coreState) {
            CoreState.IDLE -> 1.0f
            CoreState.LISTENING -> 1.55f
            CoreState.THINKING -> 2.8f
            CoreState.SPEAKING -> 1.9f
            CoreState.SLEEPING -> 0.18f
        }
        elapsedTime += rawDt * speedFactor
        shockwaveTime += rawDt

        // Gentle spring return on touch drag
        userYaw *= 0.985f
        userPitch *= 0.985f

        val targetPrimary = when {
            coreState == CoreState.SLEEPING || mode == UltronMode.SLEEP -> floatArrayOf(0.96f, 0.62f, 0.04f)
            coreState == CoreState.LISTENING -> floatArrayOf(0.06f, 0.85f, 0.98f)
            coreState == CoreState.THINKING && mode == UltronMode.ULTRON -> floatArrayOf(0.96f, 0.30f, 0.30f)
            mode == UltronMode.JARVIS -> floatArrayOf(0.13f, 0.83f, 0.93f)
            else -> floatArrayOf(0.22f, 0.74f, 0.97f)
        }
        val targetAccent = when {
            coreState == CoreState.SLEEPING || mode == UltronMode.SLEEP -> floatArrayOf(0.75f, 0.38f, 0.02f)
            coreState == CoreState.SPEAKING -> floatArrayOf(0.98f, 0.82f, 0.36f)
            mode == UltronMode.JARVIS -> floatArrayOf(0.98f, 0.75f, 0.14f)
            else -> floatArrayOf(0.94f, 0.27f, 0.27f)
        }
        for (i in 0..2) {
            curPrimary[i] += (targetPrimary[i] - curPrimary[i]) * 0.08f
            curAccent[i] += (targetAccent[i] - curAccent[i]) * 0.08f
        }
        curAmplitude += (audioAmplitude - curAmplitude) * 0.18f

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        Matrix.setLookAtM(viewMatrix, 0, 0f, 0f, 4.35f, 0f, 0f, 0f, 0f, 1f, 0f)

        // 1. Particle neural sphere
        drawParticles()

        // 2. Inner plasma cage
        drawLines(
            buffer = cageBuffer,
            count = cageCount,
            rotX = elapsedTime * 28f + userPitch,
            rotY = -elapsedTime * 36f + userYaw,
            rotZ = elapsedTime * 14f,
            scale = 1f + curAmplitude * 0.28f + sin(elapsedTime * 2.2f) * 0.04f,
            color = curAccent,
            alpha = if (coreState == CoreState.SLEEPING) 0.25f else 0.72f
        )

        // 3. Three tilted counter-rotating gyro rings
        val ringAngles = listOf(
            Triple(elapsedTime * 12f + 22f + userPitch, elapsedTime * 26f + userYaw, 0f),
            Triple(-elapsedTime * 18f + 68f + userPitch, elapsedTime * 14f + userYaw, elapsedTime * 20f),
            Triple(elapsedTime * 8f - 42f + userPitch, -elapsedTime * 22f + userYaw, -elapsedTime * 12f)
        )
        ringBuffers.forEachIndexed { idx, buf ->
            val (rx, ry, rz) = ringAngles[idx]
            val c = if (idx == 1) curAccent else curPrimary
            val alpha = when {
                coreState == CoreState.SLEEPING -> 0.18f
                idx == 2 -> 0.48f
                else -> 0.76f
            }
            drawLines(
                buffer = buf,
                count = ringCounts[idx],
                rotX = rx,
                rotY = ry,
                rotZ = rz,
                scale = 1f + curAmplitude * 0.08f,
                color = c,
                alpha = alpha
            )
        }

        // 4. Tap / voice shockwave ring
        if (shockwaveTime < 1.35f) {
            val progress = (shockwaveTime / 1.35f).coerceIn(0f, 1f)
            val s = 0.35f + progress * 2.2f
            val a = (1f - progress) * (1f - progress) * 0.9f
            drawLines(
                buffer = shockwaveBuffer,
                count = shockwaveCount,
                rotX = userPitch,
                rotY = userYaw,
                rotZ = 0f,
                scale = s,
                color = curPrimary,
                alpha = a
            )
        }
    }

    private fun drawParticles() {
        GLES30.glUseProgram(particleProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, userPitch + sin(elapsedTime * 0.5f) * 8f, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, elapsedTime * 16f + userYaw, 0f, 1f, 0f)
        val breathe = 1f + sin(elapsedTime * 1.9f) * 0.03f + curAmplitude * 0.16f
        Matrix.scaleM(modelMatrix, 0, breathe, breathe, breathe)

        val mv = FloatArray(16)
        Matrix.multiplyMM(mv, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, mv, 0)

        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(particleProgram, "uMVP"), 1, false, mvpMatrix, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(particleProgram, "uTime"), elapsedTime)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(particleProgram, "uAmp"), curAmplitude)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(particleProgram, "uPrimary"), curPrimary[0], curPrimary[1], curPrimary[2])
        GLES30.glUniform3f(GLES30.glGetUniformLocation(particleProgram, "uAccent"), curAccent[0], curAccent[1], curAccent[2])
        GLES30.glUniform1f(
            GLES30.glGetUniformLocation(particleProgram, "uAlpha"),
            if (coreState == CoreState.SLEEPING) 0.32f else 0.92f
        )

        val posLoc = GLES30.glGetAttribLocation(particleProgram, "aPos")
        val sizeLoc = GLES30.glGetAttribLocation(particleProgram, "aSize")
        GLES30.glEnableVertexAttribArray(posLoc)
        GLES30.glEnableVertexAttribArray(sizeLoc)
        spherePoints.position(0)
        sphereSizes.position(0)
        GLES30.glVertexAttribPointer(posLoc, 3, GLES30.GL_FLOAT, false, 0, spherePoints)
        GLES30.glVertexAttribPointer(sizeLoc, 1, GLES30.GL_FLOAT, false, 0, sphereSizes)
        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, sphereCount)
        GLES30.glDisableVertexAttribArray(posLoc)
        GLES30.glDisableVertexAttribArray(sizeLoc)
    }

    private fun drawLines(
        buffer: FloatBuffer,
        count: Int,
        rotX: Float,
        rotY: Float,
        rotZ: Float,
        scale: Float,
        color: FloatArray,
        alpha: Float
    ) {
        GLES30.glUseProgram(lineProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, scale, scale, scale)

        val mv = FloatArray(16)
        Matrix.multiplyMM(mv, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, mv, 0)

        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(lineProgram, "uMVP"), 1, false, mvpMatrix, 0)
        GLES30.glUniform4f(GLES30.glGetUniformLocation(lineProgram, "uColor"), color[0], color[1], color[2], alpha)

        val posLoc = GLES30.glGetAttribLocation(lineProgram, "aPos")
        GLES30.glEnableVertexAttribArray(posLoc)
        buffer.position(0)
        GLES30.glVertexAttribPointer(posLoc, 3, GLES30.GL_FLOAT, false, 0, buffer)
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, count)
        GLES30.glDisableVertexAttribArray(posLoc)
    }

    private fun buildFibonacciSphere(count: Int, radius: Float) {
        val pos = FloatArray(count * 3)
        val sizes = FloatArray(count)
        val goldenAngle = PI * (3.0 - sqrt(5.0))
        for (i in 0 until count) {
            val y = 1.0 - (i.toDouble() / (count - 1).toDouble()) * 2.0
            val rAtY = sqrt((1.0 - y * y).coerceAtLeast(0.0))
            val theta = goldenAngle * i
            val layer = if (i % 7 == 0) 0.72f else if (i % 13 == 0) 1.18f else 1.0f
            pos[i * 3] = (cos(theta) * rAtY * radius * layer).toFloat()
            pos[i * 3 + 1] = (y * radius * layer).toFloat()
            pos[i * 3 + 2] = (sin(theta) * rAtY * radius * layer).toFloat()
            sizes[i] = if (i % 11 == 0) 14f else if (i % 5 == 0) 9f else 5.5f
        }
        sphereCount = count
        spherePoints = toFloatBuffer(pos)
        sphereSizes = toFloatBuffer(sizes)
    }

    private fun buildGyroRings() {
        val configs = listOf(
            Triple(1.24f, 72, true),
            Triple(1.42f, 96, false),
            Triple(1.62f, 64, true)
        )
        val bufs = mutableListOf<FloatBuffer>()
        val counts = mutableListOf<Int>()
        for ((radius, segs, withTicks) in configs) {
            val verts = mutableListOf<Float>()
            for (i in 0 until segs) {
                if (!withTicks && i % 4 == 3) continue // segmented dashed ring
                val a0 = (2.0 * PI * i / segs).toFloat()
                val a1 = (2.0 * PI * (i + 0.82f) / segs).toFloat()
                verts.add(cos(a0) * radius); verts.add(sin(a0) * radius); verts.add(0f)
                verts.add(cos(a1) * radius); verts.add(sin(a1) * radius); verts.add(0f)
                if (withTicks && i % 3 == 0) {
                    val inner = radius - 0.055f
                    val outer = radius + 0.055f
                    verts.add(cos(a0) * inner); verts.add(sin(a0) * inner); verts.add(0f)
                    verts.add(cos(a0) * outer); verts.add(sin(a0) * outer); verts.add(0f)
                }
            }
            bufs.add(toFloatBuffer(verts.toFloatArray()))
            counts.add(verts.size / 3)
        }
        ringBuffers = bufs
        ringCounts = counts
    }

    private fun buildIcosahedronCage(scale: Float) {
        val t = ((1.0 + sqrt(5.0)) / 2.0).toFloat()
        val raw = listOf(
            floatArrayOf(-1f, t, 0f), floatArrayOf(1f, t, 0f), floatArrayOf(-1f, -t, 0f), floatArrayOf(1f, -t, 0f),
            floatArrayOf(0f, -1f, t), floatArrayOf(0f, 1f, t), floatArrayOf(0f, -1f, -t), floatArrayOf(0f, 1f, -t),
            floatArrayOf(t, 0f, -1f), floatArrayOf(t, 0f, 1f), floatArrayOf(-t, 0f, -1f), floatArrayOf(-t, 0f, 1f)
        ).map { v ->
            val len = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
            floatArrayOf(v[0] / len * scale, v[1] / len * scale, v[2] / len * scale)
        }
        val edges = mutableListOf<Float>()
        for (i in raw.indices) {
            for (j in i + 1 until raw.size) {
                val dx = raw[i][0] - raw[j][0]
                val dy = raw[i][1] - raw[j][1]
                val dz = raw[i][2] - raw[j][2]
                val dist = sqrt(dx * dx + dy * dy + dz * dz)
                if (dist < scale * 1.15f) {
                    edges.addAll(raw[i].toList())
                    edges.addAll(raw[j].toList())
                }
            }
        }
        cageCount = edges.size / 3
        cageBuffer = toFloatBuffer(edges.toFloatArray())
    }

    private fun buildShockwaveRing(segments: Int) {
        val verts = mutableListOf<Float>()
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            verts.add(cos(a0)); verts.add(sin(a0)); verts.add(0f)
            verts.add(cos(a1)); verts.add(sin(a1)); verts.add(0f)
        }
        shockwaveCount = verts.size / 3
        shockwaveBuffer = toFloatBuffer(verts.toFloatArray())
    }

    private fun toFloatBuffer(array: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(array.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(array)
                position(0)
            }

    private fun createProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragSrc)
        return GLES30.glCreateProgram().also { prog ->
            GLES30.glAttachShader(prog, vs)
            GLES30.glAttachShader(prog, fs)
            GLES30.glLinkProgram(prog)
        }
    }

    private fun compileShader(type: Int, src: String): Int =
        GLES30.glCreateShader(type).also { shader ->
            GLES30.glShaderSource(shader, src)
            GLES30.glCompileShader(shader)
        }

    companion object {
        private val PARTICLE_VERT = """
            #version 300 es
            uniform mat4 uMVP;
            uniform float uTime;
            uniform float uAmp;
            in vec3 aPos;
            in float aSize;
            out float vMix;
            out float vDepth;
            void main() {
                float wave = sin(aPos.x * 4.5 + uTime * 2.1) * cos(aPos.y * 4.2 - uTime * 1.6);
                vec3 displaced = aPos * (1.0 + wave * (0.025 + uAmp * 0.08));
                gl_Position = uMVP * vec4(displaced, 1.0);
                float distScale = clamp(3.6 / max(gl_Position.w, 1.0), 0.45, 1.6);
                gl_PointSize = aSize * distScale * (1.0 + uAmp * 0.35);
                vMix = smoothstep(-0.8, 0.8, wave);
                vDepth = clamp(1.0 - (gl_Position.z / 5.5), 0.25, 1.0);
            }
        """.trimIndent()

        private val PARTICLE_FRAG = """
            #version 300 es
            precision mediump float;
            uniform vec3 uPrimary;
            uniform vec3 uAccent;
            uniform float uAlpha;
            in float vMix;
            in float vDepth;
            out vec4 outColor;
            void main() {
                vec2 c = gl_PointCoord - vec2(0.5);
                float d = length(c) * 2.0;
                if (d > 1.0) discard;
                float core = pow(1.0 - d, 2.2);
                vec3 col = mix(uPrimary, uAccent, vMix * 0.42);
                outColor = vec4(col * (1.15 + core * 0.5), core * vDepth * uAlpha);
            }
        """.trimIndent()

        private val LINE_VERT = """
            #version 300 es
            uniform mat4 uMVP;
            in vec3 aPos;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """.trimIndent()

        private val LINE_FRAG = """
            #version 300 es
            precision mediump float;
            uniform vec4 uColor;
            out vec4 outColor;
            void main() {
                outColor = uColor;
            }
        """.trimIndent()
    }
}
