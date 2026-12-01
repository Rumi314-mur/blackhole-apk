# Black Hole Lab — Stage 2 (Milestones 1, 2 & 3)

**Black Hole Lab** is an offline Android app for exploring black hole physics with a real-time approximate 3D OpenGL ES 3.0 visualization, exact analytical Kerr radius readouts, fullscreen parameter sliders, Before/After comparison, and a 2D Schwarzschild Photon Playground.

## What is included through Stage 2

- **Stage 1 (Explore viewer)**: Animated 3D black hole (OpenGL ES 3.0), orbit drag, pinch zoom, pause/resume, Reset Camera, fullscreen sliders for Spin and Temperature (plus Controls panel for Mass, Outer Disk Radius, Thickness, Relative Visual Density, Rotation Speed, and Appearance), analytical Kerr readouts ($r_h$, $r_{\text{ph}}$, $r_{\text{ISCO}}$ in $r_g$ and km), and GPU-cached Pin / Compare with a draggable divider.
- **Stage 2 (Photon Playground — Milestone 3)**:
  - Dedicated top-down 2D Schwarzschild lab with a marked emitter at $r_0 = 30\, r_g$ outside a non-spinning black hole ($r_h = 2\, r_g$, photon sphere $r_{\text{ph}} = 3\, r_g$).
  - Double-precision RK4 null-geodesic integrator for $d^2 u / d\varphi^2 = 3u^2 - u$ running off the UI thread (`Dispatchers.Default`), with separate handling for radial shots and distinct outcomes (`Captured`, `Escaped`, `Trace limit reached`).
  - Drag-to-aim launch arrow (arrow length aids aiming only and never changes the speed of light), single-step angle buttons (`−1°`, `−0.1°`, `+0.1°`, `+1°`), Replay, Clear, and Sample Shots (`Grazing Escape`, `Grazing Capture`, `Strong Bend`, `Radial In`).
  - Distinct color and line pattern for the latest ray (solid cyan) and previous ray (dashed amber), plus bounded history.
  - Guided experiment: *"Can you find two nearby launch angles where one ray escapes and the other is captured?"* with live angles, impact parameters, and outcomes.
  - Clear Schwarzschild geometry notice on entry while preserving your Explore scene settings when you switch back.
  - JVM numerical unit tests in `KerrPhysicsTest.kt` and `SchwarzschildRayTracerTest.kt`.

---

## Pinned Toolchain

| Component | Pinned Version |
| --- | --- |
| Android Gradle Plugin (AGP) | `8.10.1` |
| Gradle | `8.11.1` |
| Kotlin & Compose Compiler Plugin | `2.1.21` |
| Jetpack Compose BOM | `2025.05.01` |
| JDK | `17` (Temurin) |
| `minSdk` | `29` (Android 10) |
| `compileSdk` / `targetSdk` | `36` (Android 16) |

> **Note about `gradle-wrapper.jar`**: `gradle-wrapper.jar` is omitted because it is a binary file. `.github/workflows/android-debug.yml` installs Gradle `8.11.1` automatically via `gradle/actions/setup-gradle@v4`, so GitHub builds work with zero secrets.

---

## Low-Storage Windows Workflow (GitHub Actions)

1. Extract `black-hole-lab-stage2.zip` into your project folder (replacing the Stage 1 files).
2. Push to your GitHub repository (using Git or uploading via GitHub web, making sure `.github/workflows/android-debug.yml` is present).
3. Open the **Actions** tab → **Build Debug APK** → wait for the green checkmark (runs both `KerrPhysicsTest` and `SchwarzschildRayTracerTest`, then builds the APK).
4. Download the **app-debug-apk** artifact ZIP, extract `app-debug.apk`, and install it on your Realme P3 Pro.

---

## Stage 2 Phone Test Checklist (Realme P3 Pro)

1. **Schwarzschild notice & settings preservation**: In **Explore**, set Spin to `+0.50`, then tap **Photon Playground**. Confirm the banner explains that the 2D lab uses non-spinning Schwarzschild geometry even when Explore has spin `+0.50`. Switch back to **Explore** and confirm Spin is still `+0.50`.
2. **Drag-to-aim & launch**: Drag from near the emitter at $30\, r_g$ to aim toward the black hole and release. Confirm the ray traces smoothly with an animated cyan photon head.
3. **Distinct line patterns**: Launch a second ray at a slightly different angle. Confirm the newest ray is **solid cyan** and the previous ray is **dashed amber**.
4. **Capture vs. Escape guided experiment**: Tap **Grazing Escape (b = 5.4 rg)** and then **Grazing Capture (b = 5.0 rg)** (or use `−0.1°` / `+0.1°` around `170.4°`). Confirm one escapes, one is captured, and the guided experiment card highlights your result with both angles and outcomes.
5. **Replay & Clear**: Tap **Replay** to re-animate the newest stored path cleanly, and **Clear** to reset the canvas.
6. **Radial shot**: Tap **Radial In (180°)** and confirm it travels straight into the horizon and reports `Captured`.

---

## Deferred to Later Stages

- **Stage 3**: Three offline presets, two guided lessons, Save Frame (MediaStore PNG), and DataStore settings persistence.
- **Stage 4**: Signed release AAB, Play App Signing guide, privacy policy, and Google Play store listing materials.
- **Stage 5**: 3840px poster export, 12-second 1080p/30fps MediaCodec orbit video, live wallpaper, and extras.
