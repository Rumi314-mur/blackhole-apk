package com.blackholelab.app.render

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import com.blackholelab.app.R
import com.blackholelab.app.model.CompareState
import com.blackholelab.app.model.PinSnapshot
import com.blackholelab.app.model.RenderQuality
import com.blackholelab.app.model.SceneState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * OpenGL ES 3.0 renderer for Black Hole Lab.
 *
 * - Renders the approximate 3D black hole scene with a fullscreen triangle fragment shader.
 * - Supports Before/After Pin comparison via two offscreen FBO textures:
 *   the pinned side is rendered ONCE and cached until the pin is replaced, the aspect ratio/size
 *   changes, or the EGL context is recreated.
 * - Supports Save Frame clean-PNG capture using the exact same scene shader at native surface
 *   dimensions with zero UI overlays and top-down row orientation.
 * - Recreates all GPU resources cleanly on EGL context loss (onSurfaceCreated).
 */
class BlackHoleRenderer(
    private val context: Context,
    private val onFpsUpdated: (Float) -> Unit,
    private val onRenderError: (String) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    private var sceneState: SceneState = SceneState()

    @Volatile
    private var compareState: CompareState = CompareState()

    @Volatile
    private var frameOffsetY: Float = 0.08f

    @Volatile
    private var isInteracting: Boolean = false

    @Volatile
    var currentAnimationTimeSec: Float = 0f
        private set

    @Volatile
    private var pendingCaptureCallback: ((Result<Bitmap>) -> Unit)? = null

    // GL-thread-only resources (recreated on every onSurfaceCreated)
    private var blackHoleProgram: ShaderProgram? = null
    private var compareProgram: ShaderProgram? = null
    private var emptyVaoId: Int = 0

    private var surfaceWidth: Int = 1
    private var surfaceHeight: Int = 1
    private var fboWidth: Int = 0
    private var fboHeight: Int = 0

    private var pinnedFbo: Int = 0
    private var pinnedTex: Int = 0
    private var liveFbo: Int = 0
    private var liveTex: Int = 0

    private var cachedPinSnapshot: PinSnapshot? = null
    private var cachedLiveCompareScene: SceneState? = null
    private var cachedCompareOffsetY: Float = Float.NaN
    private var pinnedFboValid: Boolean = false
    private var liveCompareFboValid: Boolean = false

    private var lastFrameNanos: Long = 0L
    private var fpsAccumNanos: Long = 0L
    private var fpsFrameCount: Int = 0
    private var autoDynamicScale: Float = 0.85f
    private var hasFatalError: Boolean = false

    fun updateState(
        scene: SceneState,
        compare: CompareState,
        viewportOffsetY: Float,
        interacting: Boolean
    ) {
        sceneState = scene
        compareState = compare
        frameOffsetY = viewportOffsetY
        isInteracting = interacting
    }

    /**
     * Queues a clean native-resolution frame capture on the GL thread using the same shader pipeline.
     */
    fun requestCleanFrameCapture(onCaptured: (Result<Bitmap>) -> Unit) {
        pendingCaptureCallback = onCaptured
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        blackHoleProgram = null
        compareProgram = null
        emptyVaoId = 0
        pinnedFbo = 0
        pinnedTex = 0
        liveFbo = 0
        liveTex = 0
        fboWidth = 0
        fboHeight = 0
        pinnedFboValid = false
        liveCompareFboValid = false
        lastFrameNanos = 0L
        hasFatalError = false

        try {
            blackHoleProgram = ShaderProgram.fromRawResources(
                context,
                R.raw.fullscreen_triangle,
                R.raw.black_hole
            )
            compareProgram = ShaderProgram.fromRawResources(
                context,
                R.raw.fullscreen_triangle,
                R.raw.compare_split
            )

            val vaos = IntArray(1)
            GLES30.glGenVertexArrays(1, vaos, 0)
            emptyVaoId = vaos[0]

            GLES30.glDisable(GLES30.GL_DEPTH_TEST)
            GLES30.glDisable(GLES30.GL_BLEND)
            GLES30.glClearColor(0.027f, 0.035f, 0.055f, 1.0f)
        } catch (e: Throwable) {
            hasFatalError = true
            onRenderError(e.message ?: "Failed to initialize OpenGL ES 3.0 shaders.")
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = max(1, width)
        surfaceHeight = max(1, height)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
        pinnedFboValid = false
        liveCompareFboValid = false
    }

    override fun onDrawFrame(gl: GL10?) {
        if (hasFatalError) {
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            pendingCaptureCallback?.let { cb ->
                pendingCaptureCallback = null
                cb(Result.failure(IllegalStateException("OpenGL ES 3.0 renderer unavailable.")))
            }
            return
        }

        val bhProg = blackHoleProgram ?: return
        val cmpProg = compareProgram ?: return

        val nowNanos = System.nanoTime()
        val deltaSec = if (lastFrameNanos == 0L) {
            0.016f
        } else {
            ((nowNanos - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.1f)
        }
        lastFrameNanos = nowNanos

        updateFpsAndAutoScale(deltaSec)

        val scene = sceneState
        val compare = compareState
        val offsetY = frameOffsetY

        if (!compare.isActive && !scene.isPaused && !scene.appearance.reducedMotion) {
            currentAnimationTimeSec += deltaSec * scene.disk.rotationSpeed
        }

        val targetScale = computeRenderScale(scene.appearance.quality)
        val desiredW = max(64, (surfaceWidth * targetScale).roundToInt())
        val desiredH = max(64, (surfaceHeight * targetScale).roundToInt())

        if (desiredW != fboWidth || desiredH != fboHeight || pinnedFbo == 0 || liveFbo == 0) {
            recreateFbos(desiredW, desiredH)
        }

        GLES30.glBindVertexArray(emptyVaoId)

        if (compare.isActive && compare.snapshot != null) {
            val snap = compare.snapshot
            if (!pinnedFboValid || cachedPinSnapshot != snap || cachedCompareOffsetY != offsetY) {
                renderSceneToFbo(
                    program = bhProg,
                    targetFbo = pinnedFbo,
                    width = fboWidth,
                    height = fboHeight,
                    scene = snap.scene,
                    animTime = snap.animationTimeSec,
                    viewportOffsetY = offsetY
                )
                cachedPinSnapshot = snap
                cachedCompareOffsetY = offsetY
                pinnedFboValid = true
                liveCompareFboValid = false
            }

            val alignedLiveScene = scene.copy(camera = snap.scene.camera)
            if (!liveCompareFboValid || cachedLiveCompareScene != alignedLiveScene) {
                renderSceneToFbo(
                    program = bhProg,
                    targetFbo = liveFbo,
                    width = fboWidth,
                    height = fboHeight,
                    scene = alignedLiveScene,
                    animTime = snap.animationTimeSec,
                    viewportOffsetY = offsetY
                )
                cachedLiveCompareScene = alignedLiveScene
                liveCompareFboValid = true
            }

            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
            cmpProg.use()

            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, pinnedTex)
            cmpProg.setInt("uPinnedTexture", 0)

            GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, liveTex)
            cmpProg.setInt("uLiveTexture", 1)

            cmpProg.setFloat("uDividerX", compare.dividerFraction.coerceIn(0f, 1f))
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
        } else {
            if (fboWidth == surfaceWidth && fboHeight == surfaceHeight) {
                renderSceneToFbo(
                    program = bhProg,
                    targetFbo = 0,
                    width = surfaceWidth,
                    height = surfaceHeight,
                    scene = scene,
                    animTime = currentAnimationTimeSec,
                    viewportOffsetY = offsetY
                )
            } else {
                renderSceneToFbo(
                    program = bhProg,
                    targetFbo = liveFbo,
                    width = fboWidth,
                    height = fboHeight,
                    scene = scene,
                    animTime = currentAnimationTimeSec,
                    viewportOffsetY = offsetY
                )
                GLES30.glBindFramebuffer(GLES30.GL_READ_FRAMEBUFFER, liveFbo)
                GLES30.glBindFramebuffer(GLES30.GL_DRAW_FRAMEBUFFER, 0)
                GLES30.glBlitFramebuffer(
                    0, 0, fboWidth, fboHeight,
                    0, 0, surfaceWidth, surfaceHeight,
                    GLES30.GL_COLOR_BUFFER_BIT,
                    GLES30.GL_LINEAR
                )
                GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            }
        }

        // Handle clean offscreen PNG capture using the exact same shader and camera framing
        val captureCb = pendingCaptureCallback
        if (captureCb != null) {
            pendingCaptureCallback = null
            val captureTime = if (compare.isActive && compare.snapshot != null) {
                compare.snapshot.animationTimeSec
            } else {
                currentAnimationTimeSec
            }
            val captureScene = if (compare.isActive && compare.snapshot != null) {
                scene.copy(camera = compare.snapshot.scene.camera)
            } else {
                scene
            }
            val result = captureOffscreenBitmap(
                program = bhProg,
                width = surfaceWidth,
                height = surfaceHeight,
                scene = captureScene,
                animTime = captureTime,
                viewportOffsetY = offsetY
            )
            captureCb(result)
        }

        GLES30.glBindVertexArray(0)
    }

    private fun captureOffscreenBitmap(
        program: ShaderProgram,
        width: Int,
        height: Int,
        scene: SceneState,
        animTime: Float,
        viewportOffsetY: Float
    ): Result<Bitmap> {
        var capFbo = 0
        var capTex = 0
        return try {
            val (fbo, tex) = createColorFbo(width, height)
            capFbo = fbo
            capTex = tex

            renderSceneToFbo(
                program = program,
                targetFbo = capFbo,
                width = width,
                height = height,
                scene = scene,
                animTime = animTime,
                viewportOffsetY = viewportOffsetY
            )

            val buffer = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, capFbo)
            GLES30.glPixelStorei(GLES30.GL_PACK_ALIGNMENT, 1)
            GLES30.glReadPixels(0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buffer)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)

            // Flip OpenGL bottom-up rows to standard Android top-down ARGB_8888 Bitmap
            val rawBytes = ByteArray(width * height * 4)
            buffer.rewind()
            buffer.get(rawBytes)

            val rowBytes = width * 4
            val flipped = ByteArray(rawBytes.size)
            for (y in 0 until height) {
                val srcOffset = (height - 1 - y) * rowBytes
                val dstOffset = y * rowBytes
                System.arraycopy(rawBytes, srcOffset, flipped, dstOffset, rowBytes)
            }

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(flipped))
            Result.success(bitmap)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            if (capFbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(capFbo), 0)
            if (capTex != 0) GLES30.glDeleteTextures(1, intArrayOf(capTex), 0)
        }
    }

    private fun renderSceneToFbo(
        program: ShaderProgram,
        targetFbo: Int,
        width: Int,
        height: Int,
        scene: SceneState,
        animTime: Float,
        viewportOffsetY: Float
    ) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, targetFbo)
        GLES30.glViewport(0, 0, width, height)

        val radii = scene.computeKerrRadii()
        val innerRg = scene.effectiveInnerRadiusRg().toFloat()
        val outerRg = scene.effectiveOuterRadiusRg().toFloat()

        program.use()
        program.setVec2("uResolution", width.toFloat(), height.toFloat())
        program.setFloat("uTime", animTime)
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
        program.setInt("uMaxSteps", scene.appearance.quality.maxSteps)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
    }

    private fun computeRenderScale(quality: RenderQuality): Float {
        return when (quality) {
            RenderQuality.AUTO -> if (isInteracting) autoDynamicScale.coerceAtMost(0.75f) else autoDynamicScale
            else -> quality.scaleFactor
        }
    }

    private fun updateFpsAndAutoScale(deltaSec: Float) {
        fpsAccumNanos += (deltaSec * 1_000_000_000.0).toLong()
        fpsFrameCount++
        if (fpsAccumNanos >= 500_000_000L && fpsFrameCount > 0) {
            val fps = fpsFrameCount / (fpsAccumNanos / 1_000_000_000.0f)
            onFpsUpdated(fps)
            if (sceneState.appearance.quality == RenderQuality.AUTO) {
                autoDynamicScale = when {
                    fps < 26f -> (autoDynamicScale - 0.08f).coerceAtLeast(0.60f)
                    fps > 45f && !isInteracting -> (autoDynamicScale + 0.05f).coerceAtMost(0.90f)
                    else -> autoDynamicScale
                }
            }
            fpsAccumNanos = 0L
            fpsFrameCount = 0
        }
    }

    private fun recreateFbos(width: Int, height: Int) {
        deleteFboPair()
        val (pFbo, pTex) = createColorFbo(width, height)
        val (lFbo, lTex) = createColorFbo(width, height)
        pinnedFbo = pFbo
        pinnedTex = pTex
        liveFbo = lFbo
        liveTex = lTex
        fboWidth = width
        fboHeight = height
        pinnedFboValid = false
        liveCompareFboValid = false
    }

    private fun createColorFbo(width: Int, height: Int): Pair<Int, Int> {
        val textures = IntArray(1)
        GLES30.glGenTextures(1, textures, 0)
        val texId = textures[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D,
            0,
            GLES30.GL_RGBA8,
            width,
            height,
            0,
            GLES30.GL_RGBA,
            GLES30.GL_UNSIGNED_BYTE,
            null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        val fbos = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        val fboId = fbos[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboId)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER,
            GLES30.GL_COLOR_ATTACHMENT0,
            GLES30.GL_TEXTURE_2D,
            texId,
            0
        )

        val status = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

        if (status != GLES30.GL_FRAMEBUFFER_COMPLETE) {
            throw IllegalStateException("Framebuffer incomplete (status=0x${status.toString(16)}).")
        }
        return fboId to texId
    }

    private fun deleteFboPair() {
        val fbos = intArrayOf(pinnedFbo, liveFbo).filter { it != 0 }.toIntArray()
        if (fbos.isNotEmpty()) GLES30.glDeleteFramebuffers(fbos.size, fbos, 0)
        val texs = intArrayOf(pinnedTex, liveTex).filter { it != 0 }.toIntArray()
        if (texs.isNotEmpty()) GLES30.glDeleteTextures(texs.size, texs, 0)
        pinnedFbo = 0
        pinnedTex = 0
        liveFbo = 0
        liveTex = 0
    }
}
