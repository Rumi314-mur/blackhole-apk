# Black Hole Lab — Stage 4 (v1.0.0 Google Play Release Candidate)

**Black Hole Lab** is a free, 100% offline, ad-free Android Education app for exploring black hole spin, comparing accretion disks, and tracing Schwarzschild light rays.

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
| Version | `1.0.0` (`versionCode = 1`) |

> **Note about `gradle-wrapper.jar`**: `gradle-wrapper.jar` is omitted because it is a binary file. `.github/workflows/android-debug.yml` provisions Gradle `8.11.1` via `gradle/actions/setup-gradle@v4`, so debug builds and unit tests run on GitHub Actions with **zero secrets**.

---

## 1. Quick Debug APK via GitHub Actions (Low-Storage Windows Workflow)

1. Extract `black-hole-lab-stage4.zip` and push the root files to GitHub (making sure `.github/workflows/android-debug.yml` is included).
2. Open **Actions → Build Debug APK** → download **app-debug-apk** → extract `app-debug.apk` → install on your Realme P3 Pro.

---

## 2. Building the Signed Release Android App Bundle (AAB) for Google Play

Before your **first** upload to Google Play:
1. Open `app/build.gradle.kts` and change `applicationId = "com.blackholelab.app"` to your own unique reverse-domain ID (for example, `io.github.yourusername.blackholelab`). Once uploaded to Google Play, never change `applicationId`.
2. For every subsequent upload to Play Console, increment `versionCode` by 1.

### Option A — Android Studio (Recommended on Windows)
1. Open the project folder in **Android Studio**.
2. Click **Build → Generate Signed App Bundle or APK…**.
3. Choose **Android App Bundle** → **Next**.
4. Under **Key store path**, click **Create new…** to create a private **upload keystore** (`upload-keystore.jks`).
   - Store the `.jks` file and passwords in a secure private backup (password manager + offline USB drive).
   - **NEVER** commit `.jks`, `.keystore`, or `local.keystore.properties` to GitHub, logs, or CI artifacts.
5. Select the **release** build variant and click **Create**.
6. Your signed bundle is written to:
   `app/build/outputs/bundle/release/app-release.aab`

### Option B — Reproducible Windows Command Line
1. Copy `local.keystore.properties.example` to `local.keystore.properties` (already git-ignored) and fill in your real upload keystore path, alias, and passwords.
2. Run:
   ```powershell
   .\gradlew.bat testReleaseUnitTest lintRelease bundleRelease
   ```
   *(If you haven't generated the local wrapper yet, run `gradle wrapper --gradle-version 8.11.1` once first.)*
3. Normal Gradle output path:
   `app/build/outputs/bundle/release/app-release.aab`
4. If signing credentials are missing, `bundleRelease` fails immediately with a clear error message so an unsigned release is never built accidentally.

### Play App Signing
When you upload your first AAB to Play Console, enroll in **Play App Signing**. Google manages the distribution signing key, and you use your local upload keystore (`upload-keystore.jks`) to sign future updates.

---

## 3. Google Play Materials Included in `play-store/`

- `play-store/privacy-policy.html` — Ready-to-host plain-language privacy policy webpage (fill `[PUBLISHER_SUPPORT_EMAIL]` and publish via GitHub Pages). Also readable offline inside the app via **⋮ → Privacy Policy**.
- `play-store/store-listing.md` — Play Store title, short description, full description, release notes, licence credits, and clearly marked publisher fields.
- `play-store/data-safety-and-console-guide.md` — Manifest/dependency audit, suggested Data safety answers, Ads/App Access/Content Rating/Target Audience steps, US$25 Play Console fee note, Internal Testing checklist, and the 12-tester / 14-day closed testing rule for personal accounts created after 13 Nov 2023.
- `play-store/assets/play-icon-512.png` — Original 512 × 512 Play Store app icon.
- `play-store/assets/feature-graphic-1024x500.png` — Original 1024 × 500 Play Store feature graphic.

---

## Deferred to Stage 5 (Milestone 6)

- 3840px poster export, 12-second 1080p/30fps MediaCodec orbit video, custom camera keyframes, battery-conscious live wallpaper, and optional extensions.
