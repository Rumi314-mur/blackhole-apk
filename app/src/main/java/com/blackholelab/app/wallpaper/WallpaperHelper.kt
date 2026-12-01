package com.blackholelab.app.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Helper for launching Android's native Live Wallpaper preview/chooser or Static Wallpaper cropper.
 */
object WallpaperHelper {

    /**
     * Opens Android's live wallpaper preview directly on BlackHoleWallpaperService,
     * falling back to the general Live Wallpaper chooser if the OEM blocks direct component intents.
     */
    fun launchLiveWallpaperPicker(context: Context): Boolean {
        val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(context, BlackHoleWallpaperService::class.java)
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(directIntent) }.isSuccess) {
            return true
        }

        val chooserIntent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(chooserIntent) }.isSuccess
    }

    /**
     * Opens Android's system wallpaper crop-and-set activity for a saved clean PNG content URI.
     */
    fun launchStaticWallpaperSetter(context: Context, imageUri: Uri): Boolean {
        val cropIntent = runCatching {
            WallpaperManager.getInstance(context).getCropAndSetWallpaperIntent(imageUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()

        if (cropIntent != null && runCatching { context.startActivity(cropIntent) }.isSuccess) {
            return true
        }

        val attachIntent = Intent(Intent.ACTION_ATTACH_DATA).apply {
            setDataAndType(imageUri, "image/png")
            putExtra("mimeType", "image/png")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching { context.startActivity(Intent.createChooser(attachIntent, null)) }.isSuccess
    }
}
