#version 300 es
precision highp float;

in vec2 vUv;
out vec4 fragColor;

uniform vec2 uResolution;
uniform float uTime;
uniform float uSeed;

// Camera uniforms (3D spherical orbit around black hole)
uniform float uCamYaw;
uniform float uCamPitch;
uniform float uCamDistRg;
uniform float uFrameOffsetY;

// Physics & disk uniforms (in rg = GM/c^2 units)
uniform float uSpin;
uniform float uHorizonRg;
uniform float uPhotonRg;
uniform float uInnerRadiusRg;
uniform float uOuterRadiusRg;
uniform float uTemperatureK;
uniform float uDiskThickness;
uniform float uDiskDensity;

// Appearance uniforms
uniform float uLensing;
uniform float uBrightnessAsymmetry;
uniform float uBloom;
uniform float uExposure;
uniform int uMaxSteps;

const float PI = 3.14159265359;
const float TWO_PI = 6.28318530718;

// Deterministic hash helpers for seeded stars and disk turbulence
float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float hash13(vec3 p3) {
    p3 = fract(p3 * 0.1031);
    p3 += dot(p3, p3.zyx + 31.32);
    return fract((p3.x + p3.y) * p3.z);
}

float valueNoise2D(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash12(i + vec2(0.0, 0.0));
    float b = hash12(i + vec2(1.0, 0.0));
    float c = hash12(i + vec2(0.0, 1.0));
    float d = hash12(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbmDisk(vec2 p) {
    float v = 0.0;
    float amp = 0.52;
    mat2 rot = mat2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        v += amp * valueNoise2D(p);
        p = rot * p * 2.08 + vec2(13.7, 9.2);
        amp *= 0.5;
    }
    return v;
}

// Documented illustrative temperature-to-color mapping (Kelvin).
// Warm amber around 6500 K, deep crimson-orange near 2000 K,
// pale warm-white to cool blue-white at 15000-40000 K with diminishing shift at high K.
vec3 temperatureToColor(float kelvin) {
    float k = clamp(kelvin, 1500.0, 40000.0);
    // Log-compressed progression so high temperatures show diminishing visible change
    float t = (log(k) - log(1500.0)) / (log(40000.0) - log(1500.0));
    vec3 cCold = vec3(0.85, 0.18, 0.04);    // ~1500 K deep red-orange
    vec3 cWarm = vec3(1.00, 0.58, 0.16);    // ~6000 K warm amber
    vec3 cHot  = vec3(1.00, 0.86, 0.64);    // ~13000 K pale gold-white
    vec3 cVery = vec3(0.76, 0.88, 1.00);    // ~40000 K blue-white

    if (t < 0.42) {
        return mix(cCold, cWarm, smoothstep(0.0, 0.42, t));
    } else if (t < 0.74) {
        return mix(cWarm, cHot, smoothstep(0.42, 0.74, t));
    } else {
        return mix(cHot, cVery, smoothstep(0.74, 1.0, t));
    }
}

// Procedural 3D celestial starfield on the unit sphere (restrained brightness)
vec3 sampleStarfield(vec3 dir) {
    vec3 d = normalize(dir);
    // Subtle deep-space background gradient (almost black)
    vec3 bg = vec3(0.010, 0.013, 0.022) + 0.008 * vec3(0.18, 0.25, 0.42) * pow(1.0 - abs(d.y), 3.0);

    // Two layers of seeded 3D grid stars for crisp, non-stretching celestial stars
    vec3 stars = vec3(0.0);

    // Layer 1: fine dim stars
    vec3 grid1 = d * 115.0 + vec3(uSeed * 7.13);
    vec3 cell1 = floor(grid1);
    vec3 frac1 = fract(grid1) - 0.5;
    float rnd1 = hash13(cell1);
    if (rnd1 > 0.962) {
        vec3 offset = vec3(
            hash13(cell1 + 11.3),
            hash13(cell1 + 27.9),
            hash13(cell1 + 41.7)
        ) - 0.5;
        float dist = length(frac1 - offset * 0.55);
        float intensity = smoothstep(0.24, 0.02, dist) * (0.30 + 0.55 * fract(rnd1 * 43.1));
        vec3 tint = mix(vec3(0.85, 0.90, 1.0), vec3(1.0, 0.91, 0.78), hash13(cell1 + 5.7));
        stars += tint * intensity * 0.45;
    }

    // Layer 2: sparser slightly brighter reference stars
    vec3 grid2 = d * 52.0 + vec3(uSeed * 19.31);
    vec3 cell2 = floor(grid2);
    vec3 frac2 = fract(grid2) - 0.5;
    float rnd2 = hash13(cell2);
    if (rnd2 > 0.983) {
        vec3 offset = vec3(
            hash13(cell2 + 3.1),
            hash13(cell2 + 17.4),
            hash13(cell2 + 29.8)
        ) - 0.5;
        float dist = length(frac2 - offset * 0.45);
        float intensity = smoothstep(0.22, 0.015, dist) * (0.45 + 0.55 * fract(rnd2 * 19.7));
        vec3 tint = mix(vec3(0.75, 0.86, 1.0), vec3(1.0, 0.84, 0.65), hash13(cell2 + 8.3));
        stars += tint * intensity * 0.68;
    }

    return bg + stars;
}

void main() {
    float aspect = uResolution.x / max(uResolution.y, 1.0);
    vec2 ndc = vUv * 2.0 - 1.0;

    // 3D camera basis from spherical orbit angles (yaw, pitch, distance in rg)
    float cosP = cos(uCamPitch);
    float sinP = sin(uCamPitch);
    float sinY = sin(uCamYaw);
    float cosY = cos(uCamYaw);

    vec3 camPos = vec3(
        uCamDistRg * cosP * sinY,
        uCamDistRg * sinP,
        uCamDistRg * cosP * cosY
    );

    vec3 forward = normalize(-camPos);
    vec3 worldUp = vec3(0.0, 1.0, 0.0);
    vec3 right = normalize(cross(forward, worldUp));
    vec3 up = cross(right, forward);

    // Vertical FOV factor; keep black hole framed nicely above controls via uFrameOffsetY
    float fovScale = 0.44;
    vec3 rayDir = normalize(
        forward
        + ndc.x * aspect * fovScale * right
        + (ndc.y - uFrameOffsetY) * fovScale * up
    );

    // Approximate 3D gravitational light-bending integration in rg = 1 units.
    // This is a documented real-time visual approximation (not a full numerical Kerr geodesic solver).
    vec3 pos = camPos;
    vec3 dir = rayDir;

    // Capture radius slightly above outer horizon for clean shadow edge
    float rCapture = max(uHorizonRg * 1.03, 1.08);
    float maxDist = max(uCamDistRg * 1.85, uOuterRadiusRg * 2.4 + 24.0);

    vec3 accumColor = vec3(0.0);
    float transmittance = 1.0;
    bool captured = false;
    float minR = 1e6;

    // Angular momentum magnitude h = |r x d| for Schwarzschild-like deflection term -1.5 * h^2 * r / r^5
    vec3 hVec = cross(pos, dir);
    float h2 = dot(hVec, hVec);

    vec3 baseDiskColor = temperatureToColor(uTemperatureK);
    float diskSpan = max(uOuterRadiusRg - uInnerRadiusRg, 1.5);

    for (int i = 0; i < 84; i++) {
        if (i >= uMaxSteps) break;

        float r = length(pos);
        minR = min(minR, r);

        if (r < rCapture) {
            captured = true;
            break;
        }
        if (r > maxDist && dot(pos, dir) > 0.0) {
            break;
        }

        // Adaptive step size: fine near photon sphere and equatorial disk, larger far away
        float diskProximity = abs(pos.y);
        float stepSize = clamp(r * 0.085, 0.14, 1.65);
        if (r < uOuterRadiusRg * 1.25 && diskProximity < 3.5) {
            stepSize = min(stepSize, max(0.14, diskProximity * 0.45 + 0.16));
        }

        // Approximate gravitational bending acceleration
        float invR = 1.0 / max(r, 0.5);
        float invR5 = invR * invR * invR * invR * invR;
        vec3 bendAccel = -1.5 * uLensing * h2 * pos * invR5;

        // Subtle visual frame-dragging twist proportional to signed spin a*
        vec3 spinTwist = vec3(-pos.z, 0.0, pos.x) * (0.22 * uSpin * uLensing * invR * invR * invR);

        vec3 nextDir = normalize(dir + (bendAccel + spinTwist) * stepSize);
        vec3 midPos = pos + 0.5 * (dir + nextDir) * stepSize;

        // Sample volumetric inclined accretion disk slab around y = 0
        float rXZ = length(midPos.xz);
        float halfThick = uDiskThickness * (0.28 + 0.045 * rXZ);
        if (rXZ >= uInnerRadiusRg * 0.92 && rXZ <= uOuterRadiusRg * 1.08 && abs(midPos.y) < halfThick * 2.4) {
            float radialNorm = clamp((rXZ - uInnerRadiusRg) / diskSpan, 0.0, 1.0);
            float innerFade = smoothstep(uInnerRadiusRg * 0.94, uInnerRadiusRg + 0.55, rXZ);
            float outerFade = 1.0 - smoothstep(uOuterRadiusRg * 0.72, uOuterRadiusRg, rXZ);
            float vertFade = exp(-pow(midPos.y / max(halfThick, 0.08), 2.0));

            // Differential orbital shear (counter-clockwise disk rotation from +Y)
            float phi = atan(midPos.z, midPos.x);
            float omega = 2.6 / pow(max(rXZ, 1.2), 1.35);
            float shearedAngle = phi - uTime * omega + 0.55 * log(max(rXZ, 1.1));

            // Continuous polar coordinates to avoid seam at phi = +-PI
            vec2 flowUv1 = vec2(cos(shearedAngle), sin(shearedAngle)) * (1.8 + 0.35 * rXZ) + vec2(uSeed * 3.1, uSeed * 1.7);
            vec2 flowUv2 = vec2(rXZ * 0.58 - uTime * 0.12, sin(shearedAngle * 2.0 + rXZ * 0.45));
            float n1 = fbmDisk(flowUv1 * 0.65);
            float n2 = fbmDisk(flowUv2 * 1.35 + vec2(uSeed * 5.3));
            float bands = 0.55 + 0.45 * sin(rXZ * 2.1 + n1 * 4.2);
            float filament = clamp(mix(n1, n2, 0.45) * 1.25 * bands, 0.15, 1.35);

            // Hotter inner ring gradient
            float radialTempBoost = mix(1.42, 0.52, pow(radialNorm, 0.68));
            vec3 localColor = mix(baseDiskColor * 0.75, baseDiskColor * 1.35 + vec3(0.18, 0.14, 0.09), (1.0 - radialNorm) * 0.65);

            // Relativistic Doppler beaming / brightness asymmetry
            // Counter-clockwise orbital tangent in XZ plane: (-z, 0, x)
            vec3 velDir = normalize(vec3(-midPos.z, 0.0, midPos.x));
            float approach = dot(velDir, -dir);
            float beta = clamp(sqrt(1.0 / max(rXZ, 1.6)) * 0.68, 0.05, 0.55);
            float doppler = clamp(1.0 + uBrightnessAsymmetry * approach * beta * 1.45, 0.32, 2.35);

            // Slight Doppler color shift (approaching slightly warmer/brighter white-blue, receding redder)
            vec3 dopplerTint = mix(
                vec3(1.0, 0.76, 0.58),
                vec3(0.95, 0.98, 1.06),
                clamp(0.5 + 0.5 * approach * uBrightnessAsymmetry, 0.0, 1.0)
            );

            float localDensity = innerFade * outerFade * vertFade * filament * uDiskDensity;
            float emission = localDensity * radialTempBoost * doppler * stepSize * 0.52;

            accumColor += transmittance * localColor * dopplerTint * emission;
            transmittance *= exp(-localDensity * stepSize * 0.36);

            if (transmittance < 0.015) {
                break;
            }
        }

        pos += 0.5 * (dir + nextDir) * stepSize;
        dir = nextDir;
    }

    // Subtle photon-ring accent around closest approach near uPhotonRg (restrained so disk detail stays crisp)
    float photonRingDist = abs(minR - max(uPhotonRg * 1.06, rCapture + 0.25));
    float photonRing = exp(-photonRingDist * 4.5) * uLensing * (0.14 + 0.26 * uBloom);
    vec3 ringColor = mix(baseDiskColor, vec3(1.0, 0.93, 0.80), 0.55) * photonRing * transmittance;

    vec3 bg = captured ? vec3(0.0) : sampleStarfield(dir);
    vec3 color = accumColor + ringColor + bg * transmittance;

    // Restrained soft bloom lift on bright disk core
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    color += color * smoothstep(0.55, 2.2, luma) * (uBloom * 0.22);

    // Exposure & ACES-inspired filmic tone mapping
    color *= uExposure;
    color = (color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14);
    color = clamp(color, 0.0, 1.0);

    // Gamma encode to sRGB
    color = pow(color, vec3(1.0 / 2.2));
    fragColor = vec4(color, 1.0);
}
