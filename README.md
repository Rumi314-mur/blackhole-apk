# Black Hole Lab — Stage 5 (All 6 Milestones Complete)

**Black Hole Lab** is a free, 100% offline, ad-free Android Education app for exploring black hole spin, comparing accretion disks, tracing Schwarzschild light rays, exporting 4K posters and seamless 1080p/30fps orbit videos, and running a battery-conscious live wallpaper.

## What is included across Stages 1–5 (Milestones 1–6)

1. **Explore (3D OpenGL ES 3.0 viewer)**: Animated inclined accretion disk, seeded starfield, dark shadow, approximate gravitational lensing, orbit drag, pinch zoom, pause/resume, Reset Camera, single-tap UI toggle, fullscreen sliders (Spin, Temperature, and other continuous controls), analytical Kerr readouts ($r_h$, $r_{\text{ph}}$, $r_{\text{ISCO}}$ in $r_g$ and km + coordinate-radius schematic), and GPU-cached Pin / Compare with a draggable divider.
2. **Photon Playground (2D Schwarzschild lab)**: Double-precision RK4 geodesic integrator off the UI thread, drag-to-aim launch arrow from $r_0 = 30\, r_g$, solid cyan vs. dashed amber path comparison, single-step angle controls, Replay, Clear, Sample Shots, and the capture-vs.-escape guided experiment.
3. **Learn & Presets**: Three offline presets (*Non-Spinning Reference*, *Positive-Spin Disk*, *Retrograde Disk*), two guided lessons (*Move the inner edge* and *Catch or escape?*), clean gallery PNG Save Frame, and DataStore settings persistence.
4. **Google Play Release Materials (`play-store/`)**: Fail-fast signed AAB Gradle setup, public `privacy-policy.html` + in-app Privacy Policy dialog, `store-listing.md`, `data-safety-and-console-guide.md`, and original `play-icon-512.png` + `feature-graphic-1024x500.png`.
5. **Stage 5 Exports, Wallpaper & Extras**:
   - **3840 px Poster Export**: Offscreen EGL14/OpenGL ES 3.0 PBuffer render at 3840 px long edge saved via MediaStore (`Pictures/BlackHoleLab`).
   - **12s 1080p / 30 fps Seamless Orbit Video**: 360 distinct frames spanning one full $2\pi$ revolution (no duplicated end frame) encoded via hardware `MediaCodec` H.264 + `MediaMuxer` directly into MediaStore (`Movies/BlackHoleLab`), with codec capability check, progress bar, cancellation, and cleanup.
   - **Battery-Conscious Live Wallpaper**: `BlackHoleWallpaperService` pauses GPU rendering completely whenever invisible (`onVisibilityChanged(false)`) and loads your saved DataStore settings.
   - **Bengali Localization Starter**: `app/src/main/res/values-bn/strings.xml` demonstrates zero-code-change Bengali localization.
   - **JVM Unit Tests**: `KerrPhysicsTest`, `SchwarzschildRayTracerTest`, `SceneStateComparisonTest`, and `OrbitExportMathTest`.

---

## Pinned Toolchain

| Component | Pinned Version |
| --- | --- |
| Android Gradle Plugin (AGP) | `8.10.1` |
| Gradle | `8.11.1` |
| Kotlin & Compose Compiler Plugin | `2.1.21` |
| Jetpack Compose BOM | `2025.05.01` |
| Jetpack DataStore Preferences | `1.1.1` |
| JDK | `17` (Temurin) |
| `minSdk` | `29` (Android 10) |
| `compileSdk` / `targetSdk` | `36` (Android 16) |

---

## Building & Testing

- **GitHub Actions Debug APK (zero secrets)**: Push the extracted ZIP root to GitHub → **Actions → Build Debug APK** → download `app-debug-apk`.
- **Signed Release AAB (Windows)**: Copy `local.keystore.properties.example` to `local.keystore.properties` (never commit it), set your unique `applicationId` in `app/build.gradle.kts`, and run `.\gradlew.bat testReleaseUnitTest lintRelease bundleRelease` (output: `app/build/outputs/bundle/release/app-release.aab`), or use Android Studio's **Build → Generate Signed App Bundle or APK**.

---

## Stage 5 Phone Test Checklist (Realme P3 Pro)

1. **4K Poster Export**: Open **⋮ → Export Poster & Video… → Export 3840 px Poster**. Open the saved PNG in your gallery and confirm 3840 px long edge, upright orientation, and zero UI overlays.
2. **12s Orbit Video**: Tap **Export 12s Orbit Video**, watch frame progress (`1..360`), test **Cancel** once (confirm no broken entry remains in `Movies/BlackHoleLab`), then complete a full 360-frame export and play the MP4 in your phone's gallery player to verify smooth looping.
3. **Live Wallpaper**: Long-press your home screen → **Wallpapers → Live wallpapers → Black Hole Lab**, apply it, then open another app or lock the screen to confirm smooth, low-power behavior.
4. **Bengali Localization**: Switch Android system language to **বাংলা (Bengali)** to preview the starter Bengali labels without affecting physics or rendering.

---

## Future Optional Ideas (Not Yet Implemented)

- Custom camera keyframe editor for multi-shot videos, local focus timer, scenario thumbnails, orbiting bright spot with synchronized top-down inset, full Bengali lesson prose, and sourced M87* / Cygnus X-1 reference presets.
