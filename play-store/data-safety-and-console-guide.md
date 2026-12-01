# Data Safety Inspection & Google Play Console Publishing Guide

## 1. Release Manifest, Dependency & Data-Flow Inspection

Inspected `app/src/main/AndroidManifest.xml`, `app/build.gradle.kts`, and all Kotlin sources for v1.0.0:

- **Permissions declared**: **None** (no `INTERNET`, no `ACCESS_NETWORK_STATE`, no location, camera, microphone, or storage permissions). Writing PNGs to `Pictures/BlackHoleLab` on Android 10+ (`minSdk = 29`) uses scoped `MediaStore` with `IS_PENDING`, which requires zero runtime permissions.
- **Cloud Backup**: `android:allowBackup="false"`.
- **Dependencies**: Only AndroidX Core, Lifecycle, Activity Compose, Compose UI / Material 3, Material Icons Extended, and Jetpack DataStore Preferences. Zero advertising, analytics, telemetry, or crash-reporting SDKs.
- **Native libraries (`.so`)**: None bundled by the app (pure Kotlin/JVM bytecode calling Android framework OpenGL ES 3.0), so the bundle has **no 32-bit-only native binaries** and **no 16 KB page-size native-library alignment blockers**. Always still verify the **App Bundle Explorer** in Play Console after uploading your signed AAB.
- **Data flows**:
  1. Simulation settings → local private Preferences DataStore on device.
  2. Photon paths → in-memory only (cleared when app closes).
  3. Save Frame → user-initiated local PNG write via Android `MediaStore`; sharing occurs only when the user taps **Share**.

---

## 2. Suggested Google Play Data Safety Answers

> Verify these answers against your signed release bundle before submitting.

- **Does your app collect or share any of the required user data types?** → **No**
- **Is all of the user data collected by your app encrypted in transit?** → *(Not applicable when "No" is selected)*
- **Privacy Policy URL**: Paste your live public URL hosting `play-store/privacy-policy.html` (e.g., via GitHub Pages).

---

## 3. Play Console Declarations

- **Ads**: Select **"No, my app does not contain ads."**
- **App access**: Select **"All functionality is available without special access."** (No login or test credentials needed.)
- **Content rating (IARC)**: Complete the questionnaire truthfully (educational science simulation, no violence, no user-generated content, no purchases, no data sharing).
- **Target audience**: Select the actual age groups you intend to target (if you select ages under 13, ensure you review Google Play's Families Policy requirements; for general students and adults, selecting 13+ or 18+ avoids Families-program-specific review constraints).
- **Government / Financial / Health apps**: Select **No** where applicable.

---

## 4. From Test Build to Google Play Publication

### Step 1 — Play Console Account & App Setup
1. Register a Google Play Console developer account (Google charges a **one-time US$25 registration fee**, even when your app is free) and complete identity/device verification as prompted.
2. Click **Create app**: choose **English**, **App**, and **Free**, then enter the listing from `play-store/store-listing.md`, upload `play-store/assets/play-icon-512.png`, `play-store/assets/feature-graphic-1024x500.png`, and real phone screenshots captured on your Realme P3 Pro.
3. Enroll in **Play App Signing** when creating your first release (Google manages the app signing key; you keep your private **upload keystore** safely backed up for all future updates).

### Step 2 — Internal Testing on Your Realme P3 Pro (Airplane Mode Check)
1. Build your signed release bundle (`app/build/outputs/bundle/release/app-release.aab`) — see `README.md`.
2. Upload `app-release.aab` to **Internal testing** and install it on your Realme P3 Pro via the Play opt-in link.
3. Turn on **Airplane Mode** and verify on a fresh install:
   - Adjust Spin in fullscreen slider and inspect Kerr readouts.
   - Pin and sweep the Compare divider.
   - Launch two nearby rays in Photon Playground.
   - Save a PNG frame and open it from your gallery.
   - Background and resume the app (confirm settings persist).
4. Review Play Console's **Pre-launch report** and fix any blocking warnings.

### Step 3 — Closed Testing (Personal Developer Accounts Created After 13 Nov 2023)
- For personal developer accounts created after **13 November 2023**, Google Play requires a **closed test with at least 12 testers opted in continuously for at least 14 days** before you can apply for production access.
- Ask your testers to try both guided lessons (*Move the inner edge* and *Catch or escape?*), collect genuine feedback, and upload fixes if needed. Follow the exact eligibility status shown in your Play Console dashboard.

### Step 4 — Production Submission
- Once production access is granted, select your tested AAB, confirm Free pricing and countries of distribution, review all Console tasks, and submit for Google Play review.
