package com.example.ui.components

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.core.content.ContextCompat
import com.example.data.FaceLandmarkState
import com.example.filters.FilterCatalog
import com.example.filters.FilterShaders
import com.example.filters.SnapFilter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Hardware-accelerated OpenGL ES 2.0 live camera view.
 * Connects directly to CameraX Preview.SurfaceProvider via SurfaceTexture (OES external texture)
 * and renders all 57 real-time filters (UV face warps, stylization FX, color grading) at 60fps.
 */
class CameraGlView(
    context: Context,
    private val onSurfaceProviderReady: (Preview.SurfaceProvider) -> Unit,
) : GLSurfaceView(context) {

    private val renderer = CameraShaderRenderer()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    @Volatile private var isDetached = false

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY

        renderer.onFrameAvailableCallback = {
            if (!isDetached) requestRender()
        }

        renderer.onTextureReady = { surfaceTexture ->
            val provider = Preview.SurfaceProvider { request: SurfaceRequest ->
                if (isDetached) {
                    request.willNotProvideSurface()
                    return@SurfaceProvider
                }
                val res = request.resolution
                surfaceTexture.setDefaultBufferSize(res.width, res.height)
                val surface = Surface(surfaceTexture)
                request.provideSurface(surface, mainExecutor) {
                    runCatching { surface.release() }
                }
            }
            mainHandler.post {
                if (!isDetached) {
                    onSurfaceProviderReady(provider)
                }
            }
        }
    }

    fun updateFilter(filter: SnapFilter, intensity: Float) {
        renderer.activeFilter = filter
        renderer.intensity = intensity.coerceIn(0f, 1f)
        requestRender()
    }

    fun updateMirrorFront(mirror: Boolean) {
        renderer.mirrorX = mirror
        requestRender()
    }

    fun updateFaces(faces: List<FaceLandmarkState>) {
        renderer.primaryFace = faces.firstOrNull()
        requestRender()
    }

    override fun onAttachedToWindow() {
        isDetached = false
        super.onAttachedToWindow()
    }

    override fun onDetachedFromWindow() {
        isDetached = true
        renderer.onFrameAvailableCallback = null
        renderer.onTextureReady = null
        super.onDetachedFromWindow()
    }

    private class CameraShaderRenderer : Renderer, SurfaceTexture.OnFrameAvailableListener {

        @Volatile var activeFilter: SnapFilter = FilterCatalog.original
        @Volatile var intensity: Float = 1f
        @Volatile var mirrorX: Boolean = false
        @Volatile var primaryFace: FaceLandmarkState? = null

        var onFrameAvailableCallback: (() -> Unit)? = null
        var onTextureReady: ((SurfaceTexture) -> Unit)? = null

        private var program = 0
        private var oesTextureId = 0
        private var surfaceTexture: SurfaceTexture? = null
        private val texMatrix = FloatArray(16)
        private var startTimeNs = System.nanoTime()
        private var viewWidth = 1
        private var viewHeight = 1
        @Volatile private var frameUpdated = false

        // Shader handles
        private var aPosition = 0
        private var aTexCoord = 0
        private var uTexMatrix = 0
        private var uMirrorX = 0
        private var uTime = 0
        private var uIntensity = 0
        private var uAspect = 0
        private var uWarpMode = 0
        private var uWarpStrength = 0
        private var uFaceCenter = 0
        private var uFaceRadius = 0
        private var uLeftEye = 0
        private var uRightEye = 0
        private var uMouthCenter = 0
        private var uHasFace = 0
        private var uFxStyle = 0
        private var uBrightness = 0
        private var uContrast = 0
        private var uSaturation = 0
        private var uWarmth = 0
        private var uTint = 0
        private var uFade = 0
        private var uVignette = 0
        private var uSepia = 0

        private val quadVerts: FloatBuffer = ByteBuffer.allocateDirect(8 * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
                position(0)
            }

        private val quadTex: FloatBuffer = ByteBuffer.allocateDirect(8 * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f))
                position(0)
            }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES20.glClearColor(0.04f, 0.04f, 0.04f, 1f)
            program = buildProgram(FilterShaders.VERTEX_SHADER, FilterShaders.FRAGMENT_SHADER)
            if (program == 0) return

            aPosition = GLES20.glGetAttribLocation(program, "aPosition")
            aTexCoord = GLES20.glGetAttribLocation(program, "aTexCoord")
            uTexMatrix = GLES20.glGetUniformLocation(program, "uTexMatrix")
            uMirrorX = GLES20.glGetUniformLocation(program, "uMirrorX")
            uTime = GLES20.glGetUniformLocation(program, "uTime")
            uIntensity = GLES20.glGetUniformLocation(program, "uIntensity")
            uAspect = GLES20.glGetUniformLocation(program, "uAspect")
            uWarpMode = GLES20.glGetUniformLocation(program, "uWarpMode")
            uWarpStrength = GLES20.glGetUniformLocation(program, "uWarpStrength")
            uFaceCenter = GLES20.glGetUniformLocation(program, "uFaceCenter")
            uFaceRadius = GLES20.glGetUniformLocation(program, "uFaceRadius")
            uLeftEye = GLES20.glGetUniformLocation(program, "uLeftEye")
            uRightEye = GLES20.glGetUniformLocation(program, "uRightEye")
            uMouthCenter = GLES20.glGetUniformLocation(program, "uMouthCenter")
            uHasFace = GLES20.glGetUniformLocation(program, "uHasFace")
            uFxStyle = GLES20.glGetUniformLocation(program, "uFxStyle")
            uBrightness = GLES20.glGetUniformLocation(program, "uBrightness")
            uContrast = GLES20.glGetUniformLocation(program, "uContrast")
            uSaturation = GLES20.glGetUniformLocation(program, "uSaturation")
            uWarmth = GLES20.glGetUniformLocation(program, "uWarmth")
            uTint = GLES20.glGetUniformLocation(program, "uTint")
            uFade = GLES20.glGetUniformLocation(program, "uFade")
            uVignette = GLES20.glGetUniformLocation(program, "uVignette")
            uSepia = GLES20.glGetUniformLocation(program, "uSepia")

            val tex = IntArray(1)
            GLES20.glGenTextures(1, tex, 0)
            oesTextureId = tex[0]
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

            val st = SurfaceTexture(oesTextureId)
            st.setOnFrameAvailableListener(this)
            surfaceTexture = st
            onTextureReady?.invoke(st)
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            viewWidth = width.coerceAtLeast(1)
            viewHeight = height.coerceAtLeast(1)
            GLES20.glViewport(0, 0, viewWidth, viewHeight)
        }

        override fun onFrameAvailable(surfaceTexture: SurfaceTexture?) {
            frameUpdated = true
            onFrameAvailableCallback?.invoke()
        }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            val st = surfaceTexture ?: return
            if (program == 0) return

            if (frameUpdated) {
                runCatching { st.updateTexImage() }
                frameUpdated = false
            }
            st.getTransformMatrix(texMatrix)

            val filter = activeFilter
            val g = filter.colorGrade
            val face = primaryFace
            val elapsedSec = ((System.nanoTime() - startTimeNs) / 1_000_000_000.0).toFloat()

            GLES20.glUseProgram(program)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)

            GLES20.glUniformMatrix4fv(uTexMatrix, 1, false, texMatrix, 0)
            GLES20.glUniform1i(uMirrorX, if (mirrorX) 1 else 0)
            GLES20.glUniform1f(uTime, elapsedSec)
            GLES20.glUniform1f(uIntensity, intensity)
            GLES20.glUniform1f(uAspect, viewWidth.toFloat() / viewHeight.toFloat())

            GLES20.glUniform1i(uWarpMode, filter.warpMode.shaderId)
            GLES20.glUniform1f(uWarpStrength, filter.warpStrength)
            if (face != null) {
                GLES20.glUniform1i(uHasFace, 1)
                // Flip Y because OpenGL viewCoord origin is bottom-left while ML Kit is top-left
                GLES20.glUniform2f(uFaceCenter, face.centerX, 1f - face.centerY)
                GLES20.glUniform1f(uFaceRadius, face.width * 0.85f)
                GLES20.glUniform2f(uLeftEye, face.leftEyeX, 1f - face.leftEyeY)
                GLES20.glUniform2f(uRightEye, face.rightEyeX, 1f - face.rightEyeY)
                GLES20.glUniform2f(uMouthCenter, face.mouthCenterX, 1f - face.mouthCenterY)
            } else {
                GLES20.glUniform1i(uHasFace, 0)
            }

            GLES20.glUniform1i(uFxStyle, filter.fxStyle.shaderId)
            GLES20.glUniform1f(uBrightness, g.brightness)
            GLES20.glUniform1f(uContrast, g.contrast)
            GLES20.glUniform1f(uSaturation, g.saturation)
            GLES20.glUniform1f(uWarmth, g.warmth)
            GLES20.glUniform3f(uTint, g.tintR, g.tintG, g.tintB)
            GLES20.glUniform1f(uFade, g.fade)
            GLES20.glUniform1f(uVignette, g.vignette)
            GLES20.glUniform1f(uSepia, g.sepia)

            quadVerts.position(0)
            GLES20.glEnableVertexAttribArray(aPosition)
            GLES20.glVertexAttribPointer(aPosition, 2, GLES20.GL_FLOAT, false, 0, quadVerts)

            quadTex.position(0)
            GLES20.glEnableVertexAttribArray(aTexCoord)
            GLES20.glVertexAttribPointer(aTexCoord, 2, GLES20.GL_FLOAT, false, 0, quadTex)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

            GLES20.glDisableVertexAttribArray(aPosition)
            GLES20.glDisableVertexAttribArray(aTexCoord)
        }

        private fun loadShader(type: Int, src: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, src)
            GLES20.glCompileShader(shader)
            val status = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                GLES20.glDeleteShader(shader)
                return 0
            }
            return shader
        }

        private fun buildProgram(vs: String, fs: String): Int {
            val v = loadShader(GLES20.GL_VERTEX_SHADER, vs)
            val f = loadShader(GLES20.GL_FRAGMENT_SHADER, fs)
            if (v == 0 || f == 0) return 0
            val p = GLES20.glCreateProgram()
            GLES20.glAttachShader(p, v)
            GLES20.glAttachShader(p, f)
            GLES20.glLinkProgram(p)
            val status = IntArray(1)
            GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                GLES20.glDeleteProgram(p)
                return 0
            }
            return p
        }
    }
}
