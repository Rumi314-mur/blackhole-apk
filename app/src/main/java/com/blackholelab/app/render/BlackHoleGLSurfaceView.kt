package com.blackholelab.app.render

import android.app.ActivityManager
import android.content.Context
import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.blackholelab.app.model.CompareState
import com.blackholelab.app.model.SceneState

/**
 * Checks whether the device reports OpenGL ES 3.0+ support.
 */
fun supportsOpenGlEs30(context: Context): Boolean {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
    return am.deviceConfigurationInfo.reqGlEsVersion >= 0x30000
}

/**
 * Hosts GLSurfaceView inside Jetpack Compose with proper pause/resume lifecycle handling.
 */
@Composable
fun BlackHoleViewport(
    sceneState: SceneState,
    compareState: CompareState,
    viewportOffsetY: Float,
    isInteracting: Boolean,
    onRendererReady: (BlackHoleRenderer) -> Unit,
    onFpsUpdated: (Float) -> Unit,
    onRenderError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val renderer = remember {
        BlackHoleRenderer(
            context = context.applicationContext,
            onFpsUpdated = onFpsUpdated,
            onRenderError = onRenderError
        ).also(onRendererReady)
    }

    val glSurfaceView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.onPause()
        }
    }

    AndroidView(
        factory = { glSurfaceView },
        update = {
            renderer.updateState(
                scene = sceneState,
                compare = compareState,
                viewportOffsetY = viewportOffsetY,
                interacting = isInteracting
            )
        },
        modifier = modifier
    )
}
