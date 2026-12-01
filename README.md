# Black Hole Lab — Stage 3 (Milestone 4: Feature-Complete Beta)

**Black Hole Lab** is an offline, ad-free, account-free Android Education app for exploring black hole physics with a real-time approximate 3D OpenGL ES 3.0 visualization, exact analytical Kerr readouts, fullscreen sliders, Before/After comparison, a 2D Schwarzschild Photon Playground, offline presets, guided lessons, clean gallery PNG saving, and automatic local settings persistence.

## What is included through Stage 3 (Milestones 1–4)

- **Explore (3D OpenGL ES 3.0 viewer)**: Animated inclined accretion disk, seeded 3D starfield, central dark shadow, approximate gravitational lensing (including the far-side lensed arc), orbit drag, pinch zoom, pause/resume, Reset Camera, single-tap UI hide/show, optional FPS overlay, fullscreen sliders (Spin, Temperature, and other continuous controls), analytical Kerr readouts ($r_h$, $r_{\text{ph}}$, $r_{\text{ISCO}}$ in $r_g$ and km + coordinate-radius schematic), and GPU-cached Pin / Compare with a draggable vertical divider.
- **Photon Playground (2D Schwarzschild lab)**: Double-precision RK4 integrator ($d^2 u/d\varphi^2 = 3u^2 - u$) off the UI thread, drag-to-aim launch arrow from $r_0 = 30\, r_g$, solid cyan vs. dashed amber path comparison, single-step angle controls (`±1°`, `±0.1°`), Replay, Clear, Sample Shots, and the capture-vs.-escape guided experiment.
- **Learn & Presets (Stage 3)**:
  - **Three offline presets**: *Non-Spinning Reference* ($a_* = 0.00$), *Positive-Spin Disk* ($a_* = +0.90$), and *Retrograde Disk* ($a_* = -0.90$). Modify any preset freely and reset to it anytime.
  - **Two short guided lessons**: *Lesson 1 — Move the inner edge* (auto-pins $a_* = 0$ and opens the fullscreen Spin slider) and *Lesson 2 — Catch or escape?* (opens Photon Playground with two rays straddling $b_c = 3\sqrt{3}\, r_g$), both with **Reset Experiment** and **Return to Explore**.
- **Save Frame (Stage 3)**: Saves a clean, native-resolution PNG (no UI controls, matching current camera framing in portrait or landscape) to `Pictures/BlackHoleLab` via Android `MediaStore` (`IS_PENDING = 1` → `0`, with automatic cleanup on failure). Offers one-tap **Open** (content URI) and user-initiated **Share**.
- **Saved Settings (Stage 3)**: Automatically saves and restores your latest black hole parameters, camera pose, appearance settings, and active preset offline using Jetpack DataStore Preferences.
- **JVM Unit Tests**: `KerrPhysicsTest`, `SchwarzschildRayTracerTest`, and `SceneStateComparisonTest`.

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

> **Note about `gradle-wrapper.jar`**: `gradle-wrapper.jar` is omitted because it is a binary file. `.github/workflows/android-debug.yml` provisions Gradle `8.11.1` via `gradle/actions/setup-gradle@v4` with zero secrets required.

---

## Low-Storage Windows Workflow (GitHub Actions)

1. Extract `black-hole-lab-stage3.zip` into your project folder (replacing the Stage 2 files).
2. Push to your GitHub repository (making sure `.github/workflows/android-debug.yml` is present).
3. Open **Actions → Build Debug APK** → wait for the green checkmark (runs all 3 JVM test suites and builds `app-debug.apk`).
4. Download **app-debug-apk**, extract `app-debug.apk`, and install it on your Realme P3 Pro.

---

## Stage 3 Phone Test Checklist (Realme P3 Pro)

1. **Offline check**: Turn on **Airplane Mode** and verify every screen, preset, lesson, and Save Frame works completely offline.
2. **Three presets**: Open **Learn**, load **Positive-Spin Disk** ($a_* = +0.90$) and **Retrograde Disk** ($a_* = -0.90$), verify the inner disk edge and ISCO readout shift dramatically, then tweak a control and tap **⋮ → Reset to Preset**.
3. **Lesson 1 ("Move the inner edge")**: Start Lesson 1 from **Learn**. Confirm it opens Explore at $a_* = 0$ with a pinned baseline and the Spin fullscreen slider ready. Drag Spin upward, sweep the divider, and test **Reset Experiment** and **Return to Explore**.
4. **Lesson 2 ("Catch or escape?")**: Start Lesson 2 from **Learn**. Confirm it opens Photon Playground with the escaping ($b = 5.4\, r_g$) and captured ($b = 5.0\, r_g$) rays, then test **Reset Experiment** and **Return to Explore**.
5. **Save Frame (portrait & landscape)**: Tap **⋮ → Save Frame (PNG)** in portrait, then rotate to landscape and save another. Tap **Open** to confirm clean framing, upright orientation, zero UI controls, and matching dimensions in your gallery app. Test **Share**.
6. **Saved settings persistence**: Change Spin, Temperature, and camera angle, swipe the app away from Recents, and reopen it—confirm your exact settings are restored.

---

## Deferred to Later Stages

- **Stage 4 (Milestone 5)**: Signed release AAB (`bundleRelease`), Play App Signing guide, privacy policy webpage + in-app viewer, Data safety answers, and Google Play store listing materials.
- **Stage 5 (Milestone 6)**: 3840px poster export, 12-second 1080p/30fps MediaCodec orbit video, live wallpaper, and extras.
