# Black Hole Lab — Stage 1

**Black Hole Lab** is an offline Android app for exploring black hole physics with a real-time approximate 3D OpenGL ES 3.0 visualization, exact analytical Kerr radius readouts, fullscreen parameter sliders, and Before/After comparison.

## What is included in Stage 1 (Milestones 1 & 2)

- **Animated 3D black hole viewer** (OpenGL ES 3.0): seeded 3D starfield, central dark shadow, animated inclined accretion disk, and approximate gravitational lensing (including the far-side lensed disk arc).
- **Touch controls**: 1-finger orbit drag (face-on to near edge-on), 2-finger pinch zoom, single-tap to hide/show controls, Pause/Play, and Reset Camera.
- **Fullscreen sliders**: Tap **Controls** and pick **Spin** or **Temperature** (or tap the expand icon on any other continuous slider) to collapse the panel into a single slim bottom slider with `−` / `+` buttons, Reset, and Done while keeping the black hole interactive.
- **Analytical Kerr readouts**: Exact outer event horizon ($r_h$), equatorial circular photon orbit ($r_{\text{ph}}$), and equatorial ISCO ($r_{\text{ISCO}}$) in both $r_g = GM/c^2$ and kilometres, with tap-to-explain descriptions and a coordinate-radius schematic.
- **Pin / Compare**: Freeze animation time and lock the camera, cache the pinned render on the GPU, edit the right side, and sweep the vertical divider to compare Before vs. After.
- **JVM unit tests**: Automated tests for the analytical Kerr formulas in `app/src/test/java/com/blackholelab/app/physics/KerrPhysicsTest.kt`.
- **Coming Soon placeholders**: **Photon Playground** (Stage 2) and **Learn** (Stage 3) are shown honestly as Coming Soon screens, and the `playground`, `data`, and `export` packages are ready for later stages.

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

> **Note about `gradle-wrapper.jar`**: `gradle-wrapper.jar` is a binary file that is intentionally omitted from this ZIP. The GitHub Actions workflow (`.github/workflows/android-debug.yml`) automatically installs the pinned Gradle `8.11.1` using `gradle/actions/setup-gradle@v4`, so cloud builds work right away without needing a wrapper jar or any repository secrets.

---

## Low-Storage Windows Workflow (No Android Studio Needed)

You do **not** need to install Android Studio or the Android SDK on your laptop. GitHub will build the APK in the cloud for free.

### Step 1 — Unzip the project on Windows
1. Download `black-hole-lab-stage1.zip`.
2. Right-click it → **Extract All…** into a new folder (for example, `C:\Users\YourName\Desktop\black-hole-lab`).
3. Open that folder and make sure you see `app`, `gradle`, `.github`, `build.gradle.kts`, `settings.gradle.kts`, and `README.md` directly inside it.

### Step 2 — Upload to a new GitHub repository
1. Sign in to [GitHub](https://github.com) and click **+** (top right) → **New repository**.
2. Name it `black-hole-lab`, leave it **Public** (or Private), and **do not** add a README or `.gitignore` yet. Click **Create repository**.
3. On the new repository page, click **uploading an existing file**.
   - **Important**: GitHub's web uploader sometimes skips hidden folders like `.github`. To make sure `.github/workflows/android-debug.yml` is uploaded:
     - **Recommended (easiest & cleanest)**: If you have Git installed, open PowerShell inside your extracted folder and run:
       ```powershell
       git init
       git add .
       git commit -m "Stage 1: Black Hole Lab"
       git branch -M main
       git remote add origin https://github.com/YOUR_USERNAME/black-hole-lab.git
       git push -u origin main
       ```
     - **Web-only fallback**: Drag all visible files/folders into the upload box and commit. Then click **Add file → Create new file**, type `.github/workflows/android-debug.yml` as the filename, paste the contents of `.github/workflows/android-debug.yml` from your extracted folder, and commit.

### Step 3 — Download `app-debug.apk` from GitHub Actions
1. Open the **Actions** tab in your GitHub repository.
2. Click the **Build Debug APK** workflow run (if it hasn't started automatically, click **Build Debug APK** on the left → **Run workflow**).
3. Wait 3–5 minutes for the green checkmark.
4. Click the completed run, scroll down to **Artifacts**, and click **app-debug-apk** to download the ZIP.
5. Extract `app-debug.apk` from that downloaded ZIP.

### Step 4 — Install on your Android phone (Realme P3 Pro)
1. Copy `app-debug.apk` to your phone (USB cable, Google Drive, or download it directly in your phone's browser from GitHub Actions).
2. Tap `app-debug.apk` on your phone.
3. If prompted, allow **Install unknown apps** for your file manager or browser, then tap **Install**.

---

## Optional: Building Locally in Android Studio / Windows Command Line

If you later open this project in **Android Studio** on a machine with enough storage:
1. Open the extracted folder in Android Studio (**File → Open**).
2. Android Studio reads `gradle/wrapper/gradle-wrapper.properties` (Gradle `8.11.1`) and syncs automatically.
3. To generate the local wrapper scripts (`gradlew`, `gradlew.bat`, and `gradle-wrapper.jar`) once, run `gradle wrapper --gradle-version 8.11.1` (if Gradle is on your PATH) or let Android Studio create it, then run:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
4. The debug APK is written to:
   `app/build/outputs/apk/debug/app-debug.apk`

---

## Short Phone Test Checklist (Realme P3 Pro)

1. **Launch & animation**: App opens directly to the moving amber accretion disk, dark shadow, lensed upper arc, and subtle starfield.
2. **Orbit & zoom**: Drag with 1 finger to orbit from near edge-on to face-on (disk tilts in 3D, not a flat rotating image). Pinch with 2 fingers to zoom in and out.
3. **Orientation & resume**: Rotate to landscape and back to portrait, then lock/unlock the phone—scene resumes cleanly without a black screen.
4. **Hide/show UI**: Tap empty space to hide all controls, then tap **Show Controls** (or tap empty space again) to bring them back.
5. **Fullscreen Spin slider**: Tap **Controls → Spin**. Drag from `0.00` to `+0.90` and `−0.90`. Confirm the inner disk edge moves inward for positive spin and outward for negative spin, and that you can still orbit the black hole while the slider is open.
6. **Fullscreen Temperature slider**: Tap **Controls → Disk Temperature**. Drag from cool (~2,000 K) to hot (~25,000 K) and confirm smooth color shift.
7. **Kerr readouts**: Tap the top readout bar to expand $r_h$, $r_{\text{ph}}$, and $r_{\text{ISCO}}$ in $r_g$ and km. Tap a row to read its explanation, and change **Black Hole Mass** in Controls to confirm the kilometre values update immediately.
8. **Pin / Compare (zero-seam test)**: Tap **Pin**, change nothing, and sweep the vertical divider left and right—no seam or shift should appear.
9. **Pin / Compare (live diff test)**: While pinned, tap **Adjust**, open **Spin** or **Temperature**, change the value, and sweep the divider. Confirm the left side stays pinned, the right side shows your edit, the change label updates (e.g., `Spin +0.00 → +0.50`), and **Restore Pin** / **Replace Pin** / **Done** behave as expected.
10. **Coming Soon tabs**: Tap **Photon Playground** and **Learn** in the bottom bar and confirm they display clean "Coming Soon" screens.

---

## Deferred to Later Stages

- **Stage 2**: 2D Schwarzschild Photon Playground with numerical RK4 integrator and ray tests.
- **Stage 3**: Offline presets, two guided lessons, Save Frame (MediaStore PNG), and DataStore settings persistence.
- **Stage 4**: Signed release AAB, Play App Signing guide, privacy policy, and Google Play store listing materials.
- **Stage 5**: 3840px poster export, 12-second 1080p/30fps MediaCodec orbit video, live wallpaper, and extras.
