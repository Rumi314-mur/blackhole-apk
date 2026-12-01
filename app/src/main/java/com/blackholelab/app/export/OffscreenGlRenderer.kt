package com.blackholelab.app.export

import android.content.Context
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.view.Surface
import com.blackholelab.app.R
import com.blackholelab.app.model.SceneState
import com.blackholelab.app.render.ShaderProgram

/**
 * Shared offscreen OpenGL ES 3.0 EGL14 renderer used by both the 3840px Poster Exporter
 * (PBuffer surface) and the 1080p/30fps MediaCodec Orbit Video Exporter (Surface input).
 *
 * Uses the exact same fullscreen_triangle.vert + black_hole.frag shader pipeline as the
 * interactive Explore viewport so exported posters and videos match the live preview.
 */
class OffscreenGlRenderer private constructor(
    private val eglDisplay: EGLDisplay,
    private val eglContext: EGLContext,
    private val eglSurface: EGLSurface,
    private val program: ShaderProgram,
    private val emptyVaoId: Int,
    val width: Int,
    val height: Int
) {

    fun renderFrame(
        scene: SceneState,
        animTimeSec: Float,
        viewportOffsetY: Float = 0.0f
    ) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, width, height)

        val radii = scene.computeKerrRadii()
        val innerRg = scene.effectiveInnerRadiusRg().toFloat()
        val outerRg = scene.effectiveOuterRadiusRg().toFloat()

        program.use()
        program.setVec2("uResolution", width.toFloat(), height.toFloat())
        program.setFloat("uTime", animTimeSec)
        program.setFloat("uSeed", scene.seed)

        program.setFloat("uCamYaw", scene.camera.yawRad)
        program.setFloat("uCamPitch", scene.camera.pitchRad)
        program.setFloat("uCamDistRg", scene.camera.distanceRg)
        program.setFloat("uFrameOffsetY", viewportOffsetY)

        program.setFloat("uSpin", radii.clampedSpin.toFloat())
        program.setFloat("uHorizonRg", radii.eventHorizonRg.toFloat())
        program.setFloat("uPhotonRg", radii.photonOrbitRg.toFloat())
        program.setFloat("uInnerRadiusRg", innerRg)
        program.setFloat("uOuterRadiusRg", outerRg)
        program.setFloat("uTemperatureK", scene.disk.temperatureK.toFloat())
        program.setFloat("uDiskThickness", scene.disk.thickness)
        program.setFloat("uDiskDensity", scene.disk.relativeDensity)

        program.setFloat("uLensing", scene.appearance.lensingStrength)
        program.setFloat("uBrightnessAsymmetry", scene.appearance.brightnessAsymmetry)
        program.setFloat("uBloom", scene.appearance.bloom)
        program.setFloat("uExposure", scene.appearance.exposure)
        program.setInt("uMaxSteps", 84) // Always render exports at full step fidelity

        GLES30.glBindVertexArray(emptyVaoId)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
        GLES30.glBindVertexArray(0)
        GLES30.glFinish()
    }

    fun swapBuffers(presentationTimeNs: Long) {
        EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, presentationTimeNs)
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
    }

    fun release() {
        runCatching {
            if (emptyVaoId != 0) GLES30.glDeleteVertexArrays(1, intArrayOf(emptyVaoId), 0)
            program.delete()
        }
        runCatching {
            EGL14.eglMakeCurrent(
                eglDisplay,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_CONTEXT
            )
            EGL14.eglDestroySurface(eglDisplay, eglSurface)
            EGL14.eglDestroyContext(eglDisplay, eglContext)
            EGL14.eglTerminate(eglDisplay)
        }
    }

    companion object {
        private const val EGL_RECORDABLE_ANDROID = 0x3142

        fun createForPbuffer(context: Context, width: Int, height: Int): OffscreenGlRenderer {
            return createInternal(context, width, height, windowSurface = null)
        }

        fun createForWindowSurface(
            context: Context,
            width: Int,
            height: Int,
            surface: Surface
        ): OffscreenGlRenderer {
            return createInternal(context, width, height, windowSurface = surface)
        }

        private fun createInternal(
            context: Context,
            width: Int,
            height: Int,
            windowSurface: Surface?
        ): OffscreenGlRenderer {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) {
                throw IllegalStateException("Unable to open EGL display.")
            }
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                throw IllegalStateException("Unable to initialize EGL14.")
            }

            val surfaceType = if (windowSurface != null) EGL14.EGL_WINDOW_BIT else EGL14.EGL_PBUFFER_BIT
            val configAttribs = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR,
                EGL14.EGL_SURFACE_TYPE, surfaceType,
                EGL_RECORDABLE_ANDROID, if (windowSurface != null) 1 else 0,
                EGL14.EGL_NONE
            )

            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) ||
                numConfigs[0] <= 0 || configs[0] == null
            ) {
                EGL14.eglTerminate(display)
                throw IllegalStateException("No matching OpenGL ES 3.0 EGLConfig found.")
            }
            val config = configs[0]!!

            val ctxAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 3,
                EGL14.EGL_NONE
            )
            val eglContext = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT) {
                EGL14.eglTerminate(display)
                throw IllegalStateException("Failed to create OpenGL ES 3.0 EGLContext.")
            }

            val eglSurface = if (windowSurface != null) {
                EGL14.eglCreateWindowSurface(display, config, windowSurface, intArrayOf(EGL14.EGL_NONE), 0)
            } else {
                val pbufAttribs = intArrayOf(
                    EGL14.EGL_WIDTH, width,
                    EGL14.EGL_HEIGHT, height,
                    EGL14.EGL_NONE
                )
                EGL14.eglCreatePbufferSurface(display, config, pbufAttribs, 0)
            }

            if (eglSurface == EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroyContext(display, eglContext)
                EGL14.eglTerminate(display)
                throw IllegalStateException("Failed to create EGLSurface ($width x $height).")
            }

            if (!EGL14.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)) {
                EGL14.eglDestroySurface(display, eglSurface)
                EGL14.eglDestroyContext(display, eglContext)
                EGL14.eglTerminate(display)
                throw IllegalStateException("eglMakeCurrent failed.")
            }

            val program = ShaderProgram.fromRawResources(
                context,
                R.raw.fullscreen_triangle,
                R.raw.black_hole
            )
            val vaos = IntArray(1)
            GLES30.glGenVertexArrays(1, vaos, 0)

            return OffscreenGlRenderer(
                eglDisplay = display,
                eglContext = eglContext,
                eglSurface = eglSurface,
                program = program,
                emptyVaoId = vaos[0],
                width = width,
                height = height
            )
        }
    }
}
