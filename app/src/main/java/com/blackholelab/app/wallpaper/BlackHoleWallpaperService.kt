package com.blackholelab.app.wallpaper

import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.blackholelab.app.data.SettingsRepository
import com.blackholelab.app.export.OffscreenGlRenderer
import com.blackholelab.app.model.RenderQuality
import com.blackholelab.app.model.SceneState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Battery-conscious OpenGL ES 3.0 live wallpaper for Black Hole Lab.
 *
 * - Uses the exact same Interstellar-style black_hole.frag shader as Explore.
 * - Pauses rendering completely whenever the wallpaper is invisible (onVisibilityChanged(false)),
 *   consuming zero GPU cycles when apps are open or the screen is off.
 * - Reloads the user's latest DataStore SceneState whenever the wallpaper becomes visible again,
 *   so any spin, temperature, or camera change made in Explore appears on the home screen.
 */
class BlackHoleWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = BlackHoleWallpaperEngine()

    inner class BlackHoleWallpaperEngine : Engine() {

        private val lock = Object()
        @Volatile private var running = false
        @Volatile private var visible = false
        @Volatile private var surfaceReady = false
        @Volatile private var width = 1
        @Volatile private var height = 1
        @Volatile private var sizeChanged = false
        @Volatile private var scene: SceneState = SceneState()

        private var renderThread: Thread? = null

        private fun reloadSceneAsync() {
            Thread({
                val repo = SettingsRepository(applicationContext)
                val loaded = runCatching {
                    runBlocking { repo.settingsFlow.first().scene }
                }.getOrNull() ?: return@Thread
                scene = loaded.copy(
                    appearance = loaded.appearance.copy(quality = RenderQuality.MEDIUM)
                )
            }, "BlackHoleWallpaperSync").start()
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            reloadSceneAsync()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            synchronized(lock) {
                surfaceReady = true
                running = true
                lock.notifyAll()
            }
            startRenderThread(holder)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
            super.onSurfaceChanged(holder, format, w, h)
            synchronized(lock) {
                width = w.coerceAtLeast(1)
                height = h.coerceAtLeast(1)
                sizeChanged = true
                lock.notifyAll()
            }
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            super.onVisibilityChanged(isVisible)
            if (isVisible) {
                reloadSceneAsync()
            }
            synchronized(lock) {
                visible = isVisible
                lock.notifyAll()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            stopRenderThread()
        }

        override fun onDestroy() {
            stopRenderThread()
            super.onDestroy()
        }

        private fun startRenderThread(holder: SurfaceHolder) {
            stopRenderThread()
            synchronized(lock) { running = true }
            renderThread = Thread({
                var renderer: OffscreenGlRenderer? = null
                var animTime = 0f
                var lastNanos = System.nanoTime()

                try {
                    while (running) {
                        var shouldExit = false
                        synchronized(lock) {
                            while (running && (!visible || !surfaceReady)) {
                                lock.wait()
                            }
                            if (!running) {
                                shouldExit = true
                            } else if (sizeChanged && renderer != null) {
                                renderer?.release()
                                renderer = null
                                sizeChanged = false
                            }
                        }
                        if (shouldExit) break

                        val surface = holder.surface
                        if (surface == null || !surface.isValid) {
                            Thread.sleep(60L)
                            continue
                        }

                        if (renderer == null) {
                            renderer = runCatching {
                                OffscreenGlRenderer.createForWindowSurface(
                                    applicationContext,
                                    width,
                                    height,
                                    surface
                                )
                            }.getOrNull()
                            if (renderer == null) {
                                Thread.sleep(200L)
                                continue
                            }
                            lastNanos = System.nanoTime()
                        }

                        val now = System.nanoTime()
                        val dt = ((now - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.1f)
                        lastNanos = now
                        val currentScene = scene
                        if (!currentScene.appearance.reducedMotion) {
                            animTime += dt * currentScene.disk.rotationSpeed * 0.65f
                        }

                        renderer?.renderFrame(scene = currentScene, animTimeSec = animTime, viewportOffsetY = 0.0f)
                        renderer?.swapBuffers(now)

                        // Cap at ~24 fps for battery efficiency
                        Thread.sleep(42L)
                    }
                } catch (_: InterruptedException) {
                    // Normal shutdown
                } finally {
                    renderer?.release()
                }
            }, "BlackHoleWallpaperGL").also { it.start() }
        }

        private fun stopRenderThread() {
            synchronized(lock) {
                running = false
                surfaceReady = false
                lock.notifyAll()
            }
            renderThread?.interrupt()
            runCatching { renderThread?.join(500L) }
            renderThread = null
        }
    }
}
