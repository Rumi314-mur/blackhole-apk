# Google Play Store Listing — Black Hole Lab (v1.0.0)

> **Publisher Fields to Fill Before Submission**
> - **Unique Application ID** (`app/build.gradle.kts`): `[UNIQUE_APPLICATION_ID]` (replace `com.blackholelab.app` with your own reverse-domain ID before your first Play upload)
> - **Support Email**: `[PUBLISHER_SUPPORT_EMAIL]`
> - **Live Privacy Policy URL**: `[LIVE_PRIVACY_POLICY_URL]` (host `play-store/privacy-policy.html` on GitHub Pages or your website)
> - **Real Phone Screenshots**: Capture on your Realme P3 Pro showing (1) the fullscreen Spin slider, (2) the Pin/Compare split divider, and (3) two photon paths in Photon Playground.

---

## App Details

- **App Name**: Black Hole Lab
- **Category**: Education
- **Pricing**: Free (no ads, no in-app purchases, no account required)
- **Offline Support**: 100% offline

## Short Description (70 / 80 characters)

`Explore black hole spin, compare disks, and trace light rays offline.`

## Full Description

Black Hole Lab is a free, offline interactive physics sandbox for exploring black hole geometry, accretion disks, and light bending on Android.

**Explore in 3D**
- Orbit around an animated inclined accretion disk, central shadow, and seeded starfield using touch drag and pinch zoom.
- Adjust signed dimensionless spin ($a_*$ from −0.998 to +0.998), disk temperature, log-scale mass, outer radius, thickness, visual density, and rotation speed.
- Use fullscreen bottom sliders for Spin, Temperature, and other continuous controls while keeping the black hole visible and interactive.
- Pin any scene to freeze time and lock the camera, edit parameters on the right side, and sweep the vertical divider for an aligned Before/After comparison.

**Exact Analytical Kerr Readouts**
- Inspect the outer event horizon ($r_h$), equatorial circular photon orbit ($r_{\text{ph}}$), and equatorial Innermost Stable Circular Orbit ($r_{\text{ISCO}}$) in both gravitational radii ($r_g = GM/c^2$) and kilometres.
- Tap any radius for a plain-language explanation and view the coordinate-radius schematic.
- *Scientific note*: The main 3D viewer uses a real-time approximate visualization of gravitational lensing and the far-side lensed disk arc, while the numerical readouts use exact analytical Kerr formulas.

**2D Photon Playground (Schwarzschild Geometry)**
- Switch to a top-down 2D lab tracing exact null geodesics in Schwarzschild (non-spinning) geometry using Double-precision Runge-Kutta integration ($d^2 u / d\varphi^2 = 3u^2 - u$).
- Drag an aiming arrow from $r_0 = 30\, r_g$ and release to watch whether a ray is captured, escapes, or reaches the integration step limit.
- Compare your latest two paths with distinct colors and line patterns (solid vs. dashed), fine-tune angles by ±0.1°, replay paths, or try the guided capture-vs.-escape experiment.

**Offline Presets, Guided Lessons & Clean Exports**
- Start with three offline presets (*Non-Spinning Reference*, *Positive-Spin Disk*, and *Retrograde Disk*) and two short guided lessons (*Move the inner edge* and *Catch or escape?*).
- Save clean, UI-free PNG frames directly to your device gallery via Android MediaStore.
- No ads, no accounts, no tracking, and no internet connection required.

## Release Notes (Version 1.0.0)

- Initial release of Black Hole Lab.
- Interactive OpenGL ES 3.0 black hole viewer with fullscreen sliders, analytical Kerr readouts, and Before/After Pin comparison.
- 2D Schwarzschild Photon Playground with Double-precision RK4 geodesic ray tracing and guided experiment.
- Three offline presets, two guided lessons, clean gallery PNG saving, and automatic local settings persistence.

## Licence & Open-Source Credits

- Built with Kotlin, Jetpack Compose, Material 3, AndroidX Lifecycle, and AndroidX DataStore (Apache License 2.0).
- Analytical Kerr equatorial radius formulas follow Bardeen, Press & Teukolsky (1972) and the signed-spin convention documented in Leo C. Stein's Kerr Calculator V2.
- Schwarzschild null-geodesic Binet equation ($d^2 u / d\varphi^2 = 3u^2 - u$) follows standard general relativity texts including Éric Gourgoulhon's *Geometry and Physics of Black Holes*.
- All app source code, shaders, icons, and store graphics in this repository are original works created for Black Hole Lab.
