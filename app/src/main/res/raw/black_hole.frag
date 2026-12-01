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

// --- Deterministic hash & noise helpers ---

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

float valueNoise3D(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    vec3 u = f * f * (3.0 - 2.0 * f);

    float n000 = hash13(i + vec3(0.0, 0.0, 0.0));
    float n100 = hash13(i + vec3(1.0, 0.0, 0.0));
    float n010 = hash13(i + vec3(0.0, 1.0, 0.0));
    float n110 = hash13(i + vec3(1.0, 1.0, 0.0));
    float n001 = hash13(i + vec3(0.0, 0.0, 1.0));
    float n101 = hash13(i + vec3(1.0, 0.0, 1.0));
    float n011 = hash13(i + vec3(0.0, 1.0, 1.0));
    float n111 = hash13(i + vec3(1.0, 1.0, 1.0));

    float nx00 = mix(n000, n100, u.x);
    float nx10 = mix(n010, n110, u.x);
    float nx01 = mix(n001, n101, u.x);
    float nx11 = mix(n011, n111, u.x);

    float nxy0 = mix(nx00, nx10, u.y);
    float nxy1 = mix(nx01, nx11, u.y);
    return mix(nxy0, nxy1, u.z);
}

float fbmDisk(vec2 p) {
    float v = 0.0;
    float amp = 0.50;
    mat2 rot = mat2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 5; i++) {
        v += amp * valueNoise2D(p);
        p = rot * p * 2.07 + vec2(11.3, 7.9);
        amp *= 0.50;
    }
    return v;
}

float fbmNebula3D(vec3 p) {
    float v = 0.0;
    float amp = 0.52;
    for (int i = 0; i < 4; i++) {
        v += amp * valueNoise3D(p);
        p = p * 2.04 + vec3(4.7, 9.1, 3.3);
        amp *= 0.50;
    }
    return v;
}

// Documented illustrative temperature-to-color mapping (Kelvin).
// Warm golden amber around 6500 K, deep ember-crimson near 1500 K,
// pale gold-white near 13000 K, cool blue-white at 40000 K with diminishing shift at high K.
vec3 temperatureToColor(float kelvin) {
    float k = clamp(kelvin, 1500.0, 40000.0);
    float t = (log(k) - log(1500.0)) / (log(40000.0) - log(1500.0));
    vec3 cCold = vec3(0.88, 0.19, 0.04);    // ~1500 K deep ember-orange
    vec3 cWarm = vec3(1.00, 0.57, 0.17);    // ~6500 K Gargantua warm amber
    vec3 cHot  = vec3(1.00, 0.88, 0.68);    // ~13000 K pale gold-white
    vec3 cVery = vec3(0.75, 0.88, 1.00);    // ~40000 K blue-white

    if (t < 0.42) {
        return mix(cCold, cWarm, smoothstep(0.0, 0.42, t));
    } else if (t < 0.74) {
        return mix(cWarm, cHot, smoothstep(0.42, 0.74, t));
    } else {
        return mix(cHot, cVery, smoothstep(0.74, 1.0, t));
    }
}

// Natural blackbody-like star tint from random seed in [0, 1]
vec3 starColorTint(float s) {
    if (s < 0.25) return vec3(0.70, 0.84, 1.00);      // Blue-white O/B/A
    if (s < 0.62) return vec3(0.96, 0.97, 1.00);      // Pure white F
    if (s < 0.86) return vec3(1.00, 0.91, 0.75);      // Warm yellow-white G/K
    return vec3(1.00, 0.74, 0.50);                    // Amber-gold K/M
}

// 3-layer 3D spherical starfield + subtle tilted Milky Way nebula band.
// Sampled AFTER gravitational light bending so background stars & dust stretch into Einstein arcs.
vec3 sampleStarfieldAndNebula(vec3 dir) {
    vec3 d = normalize(dir);

    // Tilted galactic plane coordinates
    vec3 galNormal = normalize(vec3(0.28, 0.88, -0.38));
    float galLat = dot(d, galNormal);
    float bandMask = exp(-galLat * galLat * 10.5);

    // Subtle deep-space cosmic dust & Milky Way glow (restrained so disk stays focal point)
    float neb1 = fbmNebula3D(d * 3.4 + vec3(uSeed * 0.37));
    float neb2 = fbmNebula3D(d * 7.8 + vec3(uSeed * 1.13 + 5.2));
    float dustLane = smoothstep(0.38, 0.68, fbmNebula3D(d * 5.2 + vec3(9.4, uSeed * 0.71, 2.1)));

    vec3 deepSpace = vec3(0.006, 0.009, 0.016);
    vec3 coolNebula = vec3(0.032, 0.052, 0.105) * neb1;
    vec3 warmDust = vec3(0.055, 0.038, 0.025) * pow(neb2, 1.6);
    vec3 nebula = (coolNebula + warmDust * 0.65) * bandMask * (1.0 - 0.55 * dustLane);

    // 3-layer 3D cell starfield (zero pole pinching)
    vec3 stars = vec3(0.0);

    // Layer 1: Dense faint background stars (boosted slightly along galactic band)
    vec3 g1 = d * 155.0 + vec3(uSeed * 5.17);
    vec3 c1 = floor(g1);
    vec3 f1 = fract(g1) - 0.5;
    float r1 = hash13(c1);
    float thresh1 = mix(0.925, 0.865, bandMask);
    if (r1 > thresh1) {
        vec3 off1 = vec3(hash13(c1 + 11.3), hash13(c1 + 27.9), hash13(c1 + 41.7)) - 0.5;
        float dist1 = length(f1 - off1 * 0.58);
        float core1 = smoothstep(0.23, 0.02, dist1);
        float mag1 = 0.22 + 0.58 * fract(r1 * 53.7);
        stars += starColorTint(hash13(c1 + 6.1)) * core1 * mag1 * 0.52;
    }

    // Layer 2: Medium crisp stars with distinct blackbody tints
    vec3 g2 = d * 78.0 + vec3(uSeed * 13.41);
    vec3 c2 = floor(g2);
    vec3 f2 = fract(g2) - 0.5;
    float r2 = hash13(c2);
    if (r2 > 0.948) {
        vec3 off2 = vec3(hash13(c2 + 3.7), hash13(c2 + 19.2), hash13(c2 + 31.8)) - 0.5;
        float dist2 = length(f2 - off2 * 0.52);
        float core2 = smoothstep(0.22, 0.015, dist2);
        float halo2 = exp(-dist2 * 9.0) * 0.22;
        float mag2 = 0.45 + 0.55 * fract(r2 * 29.3);
        stars += starColorTint(hash13(c2 + 14.9)) * (core2 + halo2) * mag2 * 0.85;
    }

    // Layer 3: Sparse hero bright stars with gentle cinematic halo
    vec3 g3 = d * 34.0 + vec3(uSeed * 23.83);
    vec3 c3 = floor(g3);
    vec3 f3 = fract(g3) - 0.5;
    float r3 = hash13(c3);
    if (r3 > 0.986) {
        vec3 off3 = vec3(hash13(c3 + 8.9), hash13(c3 + 21.5), hash13(c3 + 37.1)) - 0.5;
        float dist3 = length(f3 - off3 * 0.42);
        float core3 = smoothstep(0.18, 0.01, dist3);
        float glow3 = exp(-dist3 * 6.2) * 0.42;
        stars += starColorTint(hash13(c3 + 4.2)) * (core3 * 1.15 + glow3) * 1.10;
    }

    return deepSpace + nebula + stars;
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

    float fovScale = 0.44;
    vec3 rayDir = normalize(
        forward
        + ndc.x * aspect * fovScale * right
        + (ndc.y - uFrameOffsetY) * fovScale * up
    );

    // Approximate 3D gravitational light-bending integration in rg = 1 units.
    // Documented real-time cinematic visual approximation (exact Kerr radii shown in HUD).
    vec3 pos = camPos;
    vec3 dir = rayDir;

    float rCapture = max(uHorizonRg * 1.02, 1.06);
    float maxDist = max(uCamDistRg * 1.9, uOuterRadiusRg * 2.5 + 26.0);

    vec3 accumColor = vec3(0.0);
    float transmittance = 1.0;
    bool captured = false;
    float minR = 1e6;
    float photonRingAccum = 0.0;

    // Angular momentum squared h^2 = |r x d|^2 for gravitational deflection -1.5 * h^2 * r / r^5
    vec3 hVec = cross(pos, dir);
    float h2 = dot(hVec, hVec);

    vec3 baseDiskColor = temperatureToColor(uTemperatureK);
    vec3 hotCoreColor = mix(baseDiskColor * 1.35 + vec3(0.28, 0.24, 0.16), vec3(1.0, 0.96, 0.88), 0.55);
    vec3 coolEdgeColor = baseDiskColor * vec3(0.72, 0.42, 0.22);
    float diskSpan = max(uOuterRadiusRg - uInnerRadiusRg, 1.5);
    int stepLimit = min(max(uMaxSteps, 48), 96);

    for (int i = 0; i < 96; i++) {
        if (i >= stepLimit) break;

        float r = length(pos);
        minR = min(minR, r);

        if (r < rCapture) {
            captured = true;
            break;
        }
        if (r > maxDist && dot(pos, dir) > 0.0) {
            break;
        }

        // Adaptive step size: fine near photon sphere and equatorial disk slab for crisp lensing arcs
        float diskProximity = abs(pos.y);
        float stepSize = clamp(r * 0.075, 0.12, 1.55);
        if (r < uOuterRadiusRg * 1.30 && diskProximity < 3.8) {
            stepSize = min(stepSize, max(0.11, diskProximity * 0.40 + 0.12));
        }

        // Gravitational bending + subtle spin frame-dragging visual twist
        float invR = 1.0 / max(r, 0.5);
        float invR3 = invR * invR * invR;
        float invR5 = invR3 * invR * invR;
        vec3 bendAccel = -1.55 * uLensing * h2 * pos * invR5;
        vec3 spinTwist = vec3(-pos.z, 0.0, pos.x) * (0.24 * uSpin * uLensing * invR3);

        vec3 nextDir = normalize(dir + (bendAccel + spinTwist) * stepSize);
        vec3 midPos = pos + 0.5 * (dir + nextDir) * stepSize;

        // Accumulate subtle grazing glow near photon sphere for crisp Gargantua ring
        float rMid = length(midPos);
        float phDist = abs(rMid - max(uPhotonRg * 1.04, rCapture + 0.22));
        photonRingAccum += exp(-phDist * 7.5) * stepSize * 0.045;

        // Volumetric inclined accretion disk slab around y = 0
        float rXZ = length(midPos.xz);
        float radialNorm = clamp((rXZ - uInnerRadiusRg) / diskSpan, 0.0, 1.0);
        // Slightly flared 3D disk profile (thinner at inner edge, gently thicker outward)
        float halfThick = uDiskThickness * (0.22 + 0.055 * rXZ) * (0.72 + 0.45 * radialNorm);

        if (rXZ >= uInnerRadiusRg * 0.90 && rXZ <= uOuterRadiusRg * 1.10 && abs(midPos.y) < halfThick * 2.5) {
            float innerFade = smoothstep(uInnerRadiusRg * 0.93, uInnerRadiusRg + 0.50, rXZ);
            float outerFade = 1.0 - smoothstep(uOuterRadiusRg * 0.68, uOuterRadiusRg * 1.03, rXZ);
            float vertProfile = exp(-pow(midPos.y / max(halfThick, 0.07), 2.0));

            // Keplerian differential orbital shear (counter-clockwise from +Y)
            float phi = atan(midPos.z, midPos.x);
            float omega = 2.8 / pow(max(rXZ, 1.15), 1.38);
            float spiral = phi - uTime * omega + 0.85 * log(max(rXZ, 1.1));

            // Seamless polar coordinates (eliminates phi = +-PI seam)
            vec2 cs = vec2(cos(spiral), sin(spiral));
            vec2 flowUv1 = cs * (2.1 + 0.42 * rXZ) + vec2(uSeed * 2.9, uSeed * 1.7);
            vec2 flowUv2 = vec2(rXZ * 0.72 - uTime * 0.14, cos(spiral * 2.0 + rXZ * 0.55) * 1.8);

            float f1 = fbmDisk(flowUv1 * 0.62);
            float f2 = fbmDisk(flowUv2 * 1.25 + vec2(uSeed * 4.7));

            // Concentric turbulent plasma rings & subtle dark dust lanes
            float rings = 0.52 + 0.48 * sin(rXZ * 2.85 + f1 * 5.2);
            float dustLanes = smoothstep(0.22, 0.78, f2 * 0.75 + rings * 0.35);
            float filaments = clamp(mix(f1, f2, 0.48) * (0.65 + 0.85 * rings) * (0.55 + 0.65 * dustLanes), 0.12, 1.55);

            // Radial temperature color progression: blazing white-gold inner -> warm amber mid -> ember outer
            vec3 localColor = mix(hotCoreColor, baseDiskColor, smoothstep(0.0, 0.38, radialNorm));
            localColor = mix(localColor, coolEdgeColor, smoothstep(0.45, 1.0, radialNorm));
            float radialBright = mix(1.85, 0.42, pow(radialNorm, 0.62));

            // Relativistic Doppler beaming & subtle spectral shift
            vec3 velDir = normalize(vec3(-midPos.z, 0.0, midPos.x));
            float approach = dot(velDir, -dir);
            float beta = clamp(sqrt(1.0 / max(rXZ, 1.5)) * 0.72, 0.06, 0.58);
            float doppler = clamp(pow(1.0 + uBrightnessAsymmetry * approach * beta * 1.55, 1.35), 0.28, 2.75);

            vec3 dopplerTint = mix(
                vec3(1.00, 0.68, 0.48),   // Receding: slightly redder/dimmer
                vec3(0.95, 0.98, 1.08),   // Approaching: brighter warm white-blue
                clamp(0.5 + 0.5 * approach * uBrightnessAsymmetry, 0.0, 1.0)
            );

            float localDensity = innerFade * outerFade * vertProfile * filaments * uDiskDensity;
            float emission = localDensity * radialBright * doppler * stepSize * 0.56;

            accumColor += transmittance * localColor * dopplerTint * emission;
            transmittance *= exp(-localDensity * stepSize * 0.42);

            if (transmittance < 0.015) {
                break;
            }
        }

        pos += 0.5 * (dir + nextDir) * stepSize;
        dir = nextDir;
    }

    // Crisp, razor-thin Gargantua photon ring hugging the shadow edge
    float closestRing = exp(-abs(minR - max(uPhotonRg * 1.03, rCapture + 0.20)) * 7.2);
    float ringEnergy = (closestRing * 0.34 + min(photonRingAccum, 0.45) * 0.45) * uLensing * (0.45 + 0.75 * uBloom);
    vec3 ringColor = mix(baseDiskColor, vec3(1.0, 0.95, 0.85), 0.68) * ringEnergy * transmittance;

    vec3 bg = captured ? vec3(0.0) : sampleStarfieldAndNebula(dir);
    vec3 color = accumColor + ringColor + bg * transmittance;

    // Restrained soft bloom lift on brightest disk core & photon ring
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    color += color * smoothstep(0.55, 2.3, luma) * (uBloom * 0.26);

    // Exposure & ACES-inspired filmic tone mapping
    color *= uExposure;
    color = (color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14);
    color = clamp(color, 0.0, 1.0);

    // Gamma encode to sRGB + subtle triangular dithering to eliminate OLED dark-space banding
    color = pow(color, vec3(1.0 / 2.2));
    float dither = (hash12(gl_FragCoord.xy) + hash12(gl_FragCoord.xy + 17.3) - 1.0) * (0.5 / 255.0);
    color = clamp(color + dither, 0.0, 1.0);

    fragColor = vec4(color, 1.0);
}
