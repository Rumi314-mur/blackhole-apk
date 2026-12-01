package com.blackholelab.app.export

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES30
import com.blackholelab.app.model.SceneState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure JVM math helpers for 3840px poster dimensions and seamless 360-frame orbit video angles.
 */
object ExportMath {
    const val POSTER_LONG_EDGE_PX: Int = 3840
    const val ORBIT_VIDEO_WIDTH: Int = 1920
    const val ORBIT_VIDEO_HEIGHT: Int = 1080
    const val ORBIT_VIDEO_FPS: Int = 30
    const val ORBIT_VIDEO_DURATION_SEC: Int = 12
    const val ORBIT_VIDEO_TOTAL_FRAMES: Int = ORBIT_VIDEO_FPS * ORBIT_VIDEO_DURATION_SEC // 360

    /**
     * Computes even-aligned (width, height) preserving aspect ratio with the long edge = longEdgePx.
     */
    fun computePosterDimensions(
        aspectWidth: Int,
        aspectHeight: Int,
        longEdgePx: Int = POSTER_LONG_EDGE_PX
    ): Pair<Int, Int> {
        val safeW = max(1, aspectWidth)
        val safeH = max(1, aspectHeight)
        val targetLong = (longEdgePx / 2) * 2
        return if (safeW >= safeH) {
            val h = (((targetLong.toDouble() * safeH / safeW).roundToInt() / 2) * 2).coerceAtLeast(2)
            targetLong to h
        } else {
            val w = (((targetLong.toDouble() * safeW / safeH).roundToInt() / 2) * 2).coerceAtLeast(2)
            w to targetLong
        }
    }

    /**
     * Seamless orbit yaw for frameIndex in [0, totalFrames - 1]:
     * spans 360 distinct frames over [startYaw, startYaw + 2*PI) without duplicating frame 0 at the end.
     */
    fun orbitYawRad(startYawRad: Float, frameIndex: Int, totalFrames: Int = ORBIT_VIDEO_TOTAL_FRAMES): Float {
        require(totalFrames > 0)
        val frac = frameIndex.toDouble() / totalFrames.toDouble()
        return (startYawRad + frac * 2.0 * Math.PI).toFloat()
    }

    /**
     * Fixed simulation timestep for offscreen video rendering.
     */
    fun orbitAnimTimeSec(startTimeSec: Float, frameIndex: Int, rotationSpeed: Float, fps: Int = ORBIT_VIDEO_FPS): Float {
        return startTimeSec + (frameIndex.toFloat() / fps.toFloat()) * rotationSpeed
    }
}

/**
 * Renders a 3840-pixel-long-edge high-resolution poster offscreen using the shared OpenGL ES 3.0
 * shader pipeline and saves it cleanly to Pictures/BlackHoleLab via MediaStore.
 */
object PosterExporter {

    suspend fun exportPoster(
        context: Context,
        scene: SceneState,
        animTimeSec: Float,
        aspectWidth: Int = 16,
        aspectHeight: Int = 9
    ): Result<SavedFrameResult> = withContext(Dispatchers.Default) {
        val (w, h) = ExportMath.computePosterDimensions(aspectWidth, aspectHeight)
        var renderer: OffscreenGlRenderer? = null
        try {
            renderer = OffscreenGlRenderer.createForPbuffer(context, w, h)
            renderer.renderFrame(scene = scene, animTimeSec = animTimeSec, viewportOffsetY = 0.0f)

            val buffer = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
            GLES30.glPixelStorei(GLES30.GL_PACK_ALIGNMENT, 1)
            GLES30.glReadPixels(0, 0, w, h, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buffer)

            val raw = ByteArray(w * h * 4)
            buffer.rewind()
            buffer.get(raw)

            val rowBytes = w * 4
            val flipped = ByteArray(raw.size)
            for (y in 0 until h) {
                System.arraycopy(raw, (h - 1 - y) * rowBytes, flipped, y * rowBytes, rowBytes)
            }

            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(flipped))

            FrameSaver.savePngToGallery(context, bitmap)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            renderer?.release()
        }
    }
}
