package com.example.ui.components

import android.graphics.PixelFormat
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private class HologramGlRenderer : GLSurfaceView.Renderer {

    @Volatile var audioLevel: Float = 0f
    @Volatile var activeState: Boolean = false
    @Volatile var userYawRad: Float = 0f
    @Volatile var userPitchRad: Float = 0.28f
    @Volatile var primaryColor: Color = Color(0xFF00E5FF)
    @Volatile var secondaryColor: Color = Color(0xFF7C4DFF)

    private var program = 0
    private var posHandle = 0
    private var mvpHandle = 0
    private var colorHandle = 0
    private var pointSizeHandle = 0

    private lateinit var vertexBuffer: FloatBuffer
    private var vertexCount = 0
    private val baseVertices: FloatArray

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)
    private var startTimeMs = System.currentTimeMillis()

    init {
        val latBands = 12
        val lonBands = 18
        val coords = ArrayList<Float>(latBands * lonBands * 6)
        for (lat in 0..latBands) {
            val theta = (lat * PI / latBands).toFloat()
            val sinTheta = sin(theta)
            val cosTheta = cos(theta)
            for (lon in 0 until lonBands) {
                val phi = (lon * 2.0 * PI / lonBands).toFloat()
                val x = cos(phi) * sinTheta
                val y = cosTheta
                val z = sin(phi) * sinTheta
                coords.add(x)
                coords.add(y)
                coords.add(z)
            }
        }
        baseVertices = coords.toFloatArray()
        vertexCount = baseVertices.size / 3
        vertexBuffer = ByteBuffer.allocateDirect(baseVertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        vertexBuffer.put(baseVertices)
        vertexBuffer.position(0)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val vertexShaderSrc = """
            uniform mat4 uMvpMatrix;
            uniform float uPointSize;
            attribute vec4 vPosition;
            void main() {
                gl_Position = uMvpMatrix * vPosition;
                gl_PointSize = uPointSize;
            }
        """.trimIndent()

        val fragmentShaderSrc = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                vec2 c = gl_PointCoord - vec2(0.5);
                if (dot(c, c) > 0.25) discard;
                gl_FragColor = uColor;
            }
        """.trimIndent()

        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexShaderSrc)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderSrc)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vShader)
            GLES20.glAttachShader(it, fShader)
            GLES20.glLinkProgram(it)
        }
        posHandle = GLES20.glGetAttribLocation(program, "vPosition")
        mvpHandle = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        colorHandle = GLES20.glGetUniformLocation(program, "uColor")
        pointSizeHandle = GLES20.glGetUniformLocation(program, "uPointSize")
        startTimeMs = System.currentTimeMillis()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = if (height > 0) width.toFloat() / height.toFloat() else 1f
        Matrix.frustumM(projMatrix, 0, -ratio, ratio, -1f, 1f, 2f, 10f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0) return

        val elapsedSec = (System.currentTimeMillis() - startTimeMs) / 1000f
        val amp = audioLevel.coerceIn(0f, 1f)
        val waveSpeed = if (activeState) 5.5f else 2.1f

        // Displace sphere vertices radially based on live audio frequency/amplitude
        val deformed = FloatArray(baseVertices.size)
        var i = 0
        while (i < baseVertices.size) {
            val x = baseVertices[i]
            val y = baseVertices[i + 1]
            val z = baseVertices[i + 2]
            val harmonic = sin(y * 7.5f + elapsedSec * waveSpeed) * cos(x * 6.0f - elapsedSec * 3.2f)
            val radialBoost = 1f + (amp * 0.24f * harmonic) + (if (activeState) 0.05f * sin(elapsedSec * 4f) else 0f)
            deformed[i] = x * radialBoost
            deformed[i + 1] = y * radialBoost
            deformed[i + 2] = z * radialBoost
            i += 3
        }
        vertexBuffer.clear()
        vertexBuffer.put(deformed)
        vertexBuffer.position(0)

        Matrix.setLookAtM(viewMatrix, 0, 0f, 0f, 3.35f, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.setIdentityM(modelMatrix, 0)
        val yawDeg = (elapsedSec * (if (activeState) 42f else 20f)) + Math.toDegrees(userYawRad.toDouble()).toFloat()
        val pitchDeg = Math.toDegrees(userPitchRad.toDouble()).toFloat()
        Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)

        Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, tempMatrix, 0)

        GLES20.glUseProgram(program)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 12, vertexBuffer)
        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)

        val mixColor = if (amp > 0.35f) secondaryColor else primaryColor
        GLES20.glUniform4f(colorHandle, mixColor.red, mixColor.green, mixColor.blue, 0.72f + amp * 0.25f)
        GLES20.glUniform1f(pointSizeHandle, 5.0f + amp * 5.5f)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, vertexCount)

        GLES20.glUniform4f(colorHandle, primaryColor.red, primaryColor.green, primaryColor.blue, 0.28f + amp * 0.35f)
        GLES20.glLineWidth(1.6f)
        GLES20.glDrawArrays(GLES20.GL_LINE_STRIP, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(posHandle)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }
}

@Composable
fun MayaGlHologramSphere(
    audioLevel: Float,
    voiceActive: Boolean,
    yawOffset: Float,
    pitchOffset: Float,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    if (LocalInspectionMode.current) return
    val renderer = remember { HologramGlRenderer() }
    renderer.audioLevel = audioLevel
    renderer.activeState = voiceActive
    renderer.userYawRad = yawOffset
    renderer.userPitchRad = pitchOffset
    renderer.primaryColor = primaryColor
    renderer.secondaryColor = secondaryColor

    var surfaceViewRef: GLSurfaceView? = remember { null }
    DisposableEffect(Unit) {
        onDispose {
            surfaceViewRef?.onPause()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                holder.setFormat(PixelFormat.TRANSLUCENT)
                setZOrderOnTop(true)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                surfaceViewRef = this
            }
        }
    )
}
