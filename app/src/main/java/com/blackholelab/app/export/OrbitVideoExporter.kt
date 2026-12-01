package com.blackholelab.app.export

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.blackholelab.app.model.SceneState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedVideoResult(
    val contentUri: Uri,
    val displayName: String,
    val width: Int,
    val height: Int,
    val frameCount: Int
)

/**
 * Exports a seamless 12-second 1080p/30fps MP4 orbit video (360 distinct frames spanning one full
 * 2*pi revolution without duplicating frame 0 at the end) using MediaCodec hardware encoding and
 * MediaMuxer written directly to MediaStore (Movies/BlackHoleLab) with IS_PENDING cleanup.
 */
object OrbitVideoExporter {

    private const val MIME_AVC = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val BITRATE_BPS = 10_000_000

    /**
     * Checks whether the device has a video/avc encoder supporting 1920x1080 at 30 fps.
     */
    fun findSupportedAvcEncoder(width: Int, height: Int, fps: Int): String? {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        for (info in list.codecInfos) {
            if (!info.isEncoder) continue
            if (!info.supportedTypes.any { it.equals(MIME_AVC, ignoreCase = true) }) continue
            val caps = runCatching { info.getCapabilitiesForType(MIME_AVC) }.getOrNull() ?: continue
            val videoCaps = caps.videoCapabilities ?: continue
            if (videoCaps.areSizeAndRateSupported(width, height, fps.toDouble())) {
                return info.name
            }
        }
        return null
    }

    suspend fun exportOrbitVideo(
        context: Context,
        scene: SceneState,
        startAnimTimeSec: Float,
        onProgress: (frameDone: Int, totalFrames: Int) -> Unit
    ): Result<SavedVideoResult> = withContext(Dispatchers.Default) {
        val width = ExportMath.ORBIT_VIDEO_WIDTH
        val height = ExportMath.ORBIT_VIDEO_HEIGHT
        val fps = ExportMath.ORBIT_VIDEO_FPS
        val totalFrames = ExportMath.ORBIT_VIDEO_TOTAL_FRAMES

        val encoderName = findSupportedAvcEncoder(width, height, fps)
            ?: return@withContext Result.failure(
                UnsupportedOperationException("No hardware H.264 encoder supporting ${width}x${height} @ ${fps}fps was found.")
            )

        val resolver = context.contentResolver
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val displayName = "BlackHoleLab_Orbit_$timestamp.mp4"

        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/BlackHoleLab")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext Result.failure(IOException("Unable to create MediaStore video entry."))

        var pfd: android.os.ParcelFileDescriptor? = null
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var renderer: OffscreenGlRenderer? = null
        var muxerStarted = false

        try {
            pfd = resolver.openFileDescriptor(uri, "rw")
                ?: throw IOException("Unable to open video file descriptor.")

            val format = MediaFormat.createVideoFormat(MIME_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, BITRATE_BPS)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            codec = MediaCodec.createByCodecName(encoderName)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(pfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            renderer = OffscreenGlRenderer.createForWindowSurface(context, width, height, inputSurface)

            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1
            val startYaw = scene.camera.yawRad

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    codec.signalEndOfInputStream()
                }
                while (true) {
                    val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) throw IllegalStateException("Encoder format changed twice.")
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIndex >= 0 -> {
                            val encodedData = codec.getOutputBuffer(outIndex)
                                ?: throw IllegalStateException("Null encoder output buffer.")
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }
                            if (bufferInfo.size > 0 && muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                            }
                            codec.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val frameYaw = ExportMath.orbitYawRad(startYaw, frameIdx, totalFrames)
                val frameTimeSec = ExportMath.orbitAnimTimeSec(
                    startTimeSec = startAnimTimeSec,
                    frameIndex = frameIdx,
                    rotationSpeed = scene.disk.rotationSpeed,
                    fps = fps
                )
                val frameScene = scene.copy(camera = scene.camera.copy(yawRad = frameYaw))

                renderer.renderFrame(scene = frameScene, animTimeSec = frameTimeSec, viewportOffsetY = 0.0f)
                val ptsNs = (frameIdx.toLong() * 1_000_000_000L) / fps.toLong()
                renderer.swapBuffers(ptsNs)

                drainEncoder(endOfStream = false)
                onProgress(frameIdx + 1, totalFrames)
            }

            drainEncoder(endOfStream = true)

            if (muxerStarted) {
                muxer.stop()
                muxerStarted = false
            }

            // Publish completed MP4 in MediaStore
            val publish = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
            resolver.update(uri, publish, null, null)

            Result.success(
                SavedVideoResult(
                    contentUri = uri,
                    displayName = displayName,
                    width = width,
                    height = height,
                    frameCount = totalFrames
                )
            )
        } catch (ce: CancellationException) {
            runCatching { resolver.delete(uri, null, null) }
            throw ce
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            Result.failure(t)
        } finally {
            runCatching { renderer?.release() }
            runCatching {
                codec?.stop()
                codec?.release()
            }
            runCatching {
                if (muxerStarted) muxer?.stop()
                muxer?.release()
            }
            runCatching { pfd?.close() }
        }
    }
}
