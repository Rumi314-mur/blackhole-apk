package com.blackholelab.app.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedFrameResult(
    val contentUri: Uri,
    val displayName: String,
    val width: Int,
    val height: Int
)

/**
 * Saves a clean PNG bitmap to the Android Gallery using MediaStore with IS_PENDING = 1,
 * publishes it only after the write completes, and deletes the pending entry on any failure
 * so no broken gallery record is ever left behind (Master Prompt Section 5 & Section 6 Test 4).
 */
object FrameSaver {

    suspend fun savePngToGallery(
        context: Context,
        bitmap: Bitmap
    ): Result<SavedFrameResult> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val displayName = "BlackHoleLab_$timestamp.png"

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/BlackHoleLab"
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext Result.failure(IOException("Unable to create MediaStore entry."))

        try {
            val out = resolver.openOutputStream(uri)
                ?: throw IOException("Unable to open output stream for gallery image.")
            out.use { stream ->
                val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                if (!ok) throw IOException("PNG compression failed.")
            }

            val publishValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, publishValues, null, null)

            Result.success(
                SavedFrameResult(
                    contentUri = uri,
                    displayName = displayName,
                    width = bitmap.width,
                    height = bitmap.height
                )
            )
        } catch (t: Throwable) {
            // Remove incomplete pending entry so no broken gallery item remains
            runCatching { resolver.delete(uri, null, null) }
            Result.failure(t)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }
}
