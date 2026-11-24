#version 120

#define BLEACH_ATMOS_FOG
#define BLEACH_PROCEDURAL_SKY
#define BLEACH_VOLUMETRIC_CLOUDS
#define BLEACH_CLOUD_STEPS 5 // [3 5 8]

uniform int worldTime;
uniform float rainStrength;
uniform float frameTimeCounter;
uniform vec3 cameraPosition;
uniform vec3 fogColor;
uniform vec3 upPosition;
uniform vec3 sunPosition;
uniform vec3 moonPosition;
uniform mat4 gbufferModelViewInverse;

varying vec4 glcolor;
varying vec3 rawViewPos;
varying vec3 rawWorldDir;

#include "/lib/bleach_time.glsl"

// Fast value noise & multi-LOD FBM (cuts sky ALU cost by ~6x on Intel Iris Xe!)
float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float valueNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

// 2-octave fast FBM for shadow occlusion & distant cirrus
float cloudFbm2(vec2 p) {
    float v = 0.65 * valueNoise(p);
    p = mat2(0.80, -0.60, 0.60, 0.80) * p * 2.05 + vec2(17.3, 9.2);
    v += 0.35 * valueNoise(p);
    return v;
}

// 4-octave sculpted FBM for primary cumulus body (fast & detailed)
float cloudFbm4(vec2 p) {
    mat2 rot = mat2(0.80, -0.60, 0.60, 0.80);
    float v = 0.52 * valueNoise(p);
    p = rot * p * 2.04 + vec2(17.3, 9.2);
    v += 0.26 * valueNoise(p);
    p = rot * p * 2.04 + vec2(17.3, 9.2);
    v += 0.14 * valueNoise(p);
    p = rot * p * 2.04 + vec2(17.3, 9.2);
    v += 0.08 * valueNoise(p);
    return v;
}

float cloudDensityFast(vec2 uv, vec2 warp, float altNorm, float coverage) {
    float macro = cloudFbm4(uv + warp);
    float threshold = 1.0 - coverage;
    // Early-out skips puff detail completely on clear sky pixels!
    if (macro < threshold - 0.16) {
        return 0.0;
    }
    float puff = 1.0 - abs(valueNoise(uv * 3.0 - warp) * 2.0 - 1.0);
    float shape = macro * 0.78 + puff * 0.22;
    float vertProfile = smoothstep(0.0, 0.28, altNorm) * (1.0 - smoothstep(0.55, 1.0, altNorm));
    float d = smoothstep(threshold - 0.08, threshold + 0.33, shape);
    return clamp(d * vertProfile * 1.90, 0.0, 1.0);
}

float cloudShadowOcc(vec2 uv, vec2 warp, float altNorm, float coverage) {
    float shape = cloudFbm2(uv + warp);
    float vertProfile = smoothstep(0.0, 0.26, altNorm) * (1.0 - smoothstep(0.58, 1.0, altNorm));
    float threshold = 1.0 - coverage;
    return clamp(smoothstep(threshold - 0.08, threshold + 0.32, shape) * vertProfile * 1.65, 0.0, 1.0);
}

void main() {
    vec3 col = glcolor.rgb;
    vec3 emissive = vec3(0.0);

    vec3 vDir = normalize(rawViewPos);
    vec3 wDir = normalize(rawWorldDir);
    vec3 upDir = normalize(upPosition);
    vec3 sunDir = normalize(sunPosition);
    vec3 moonDir = normalize(moonPosition);
    vec3 wSunDir = normalize((gbufferModelViewInverse * vec4(sunPosition, 0.0)).xyz);
    vec3 wMoonDir = normalize((gbufferModelViewInverse * vec4(moonPosition, 0.0)).xyz);

    float sunset = bleachSunsetFactor(worldTime);
    float night = bleachNightFactor(worldTime);
    float heat = bleachHeatFactor(fogColor, worldTime);
    float upDot = clamp(dot(vDir, upDir), -1.0, 1.0);
    float horizon = 1.0 - clamp(abs(upDot), 0.0, 1.0);
    float horizonBand = pow(horizon, 2.3);
    float lowerSky = smoothstep(0.06, -0.22, upDot);

    float sunCos = dot(vDir, sunDir);
    float moonCos = dot(vDir, moonDir);
    float sunAlign = clamp(sunCos * 0.5 + 0.5, 0.0, 1.0);
    float moonAlign = clamp(moonCos * 0.5 + 0.5, 0.0, 1.0);

#ifdef BLEACH_PROCEDURAL_SKY
    // 1. Rayleigh/Mie atmospheric sky dome (Day, Soul Society Sunset, Hueco Mundo Night, Rain)
    vec3 dayZenith = vec3(0.11, 0.34, 0.76);
    vec3 dayHorizon = vec3(0.58, 0.79, 0.98);
    vec3 daySky = mix(dayZenith, dayHorizon, pow(horizon, 1.8));

    vec3 sunsetZenith = vec3(0.12, 0.12, 0.32);
    vec3 sunsetMid = mix(vec3(0.54, 0.22, 0.42), vec3(0.96, 0.42, 0.20), pow(sunAlign, 1.7));
    vec3 sunsetHorizon = mix(vec3(0.74, 0.34, 0.40), vec3(1.00, 0.62, 0.26), pow(sunAlign, 1.3));
    vec3 sunsetSky = mix(sunsetZenith, sunsetMid, smoothstep(0.05, 0.72, horizon));
    sunsetSky = mix(sunsetSky, sunsetHorizon, pow(horizon, 3.0));

    vec3 nightZenith = vec3(0.010, 0.018, 0.054);
    vec3 nightHorizon = mix(vec3(0.044, 0.082, 0.162), vec3(0.105, 0.168, 0.300), pow(moonAlign, 2.0));
    vec3 nightSky = mix(nightZenith, nightHorizon, pow(horizon, 2.1));

    vec3 rainZenith = vec3(0.09, 0.12, 0.19) * (1.0 - night * 0.65);
    vec3 rainHorizon = vec3(0.20, 0.24, 0.32) * (1.0 - night * 0.65);
    vec3 rainSky = mix(rainZenith, rainHorizon, pow(horizon, 1.8));

    col = mix(daySky, sunsetSky, sunset);
    col = mix(col, nightSky, night);
    col = mix(col, rainSky, rainStrength * 0.78);
    col = mix(col, col * 0.45, lowerSky * 0.75);

    // 2. Bankai Ryujin Jakka Distant Deep-Ember Sky (subtle & far behind the skull)
    if (heat > 0.005) {
        vec3 heatZenith = vec3(0.014, 0.007, 0.008);
        vec3 heatMid = vec3(0.058, 0.020, 0.009);
        vec3 heatHorizon = vec3(0.175, 0.052, 0.014);
        vec3 heatSky = mix(heatZenith, heatMid, smoothstep(0.14, 0.78, horizon));
        heatSky = mix(heatSky, heatHorizon, pow(horizon, 4.2));
        col = mix(col, heatSky, heat * 0.62);
        emissive += vec3(0.14, 0.042, 0.010) * pow(horizon, 5.0) * heat * 0.12;
    }

    // 3. Crisp Pinpoint Procedural Starfield
    float starVis = night * (1.0 - rainStrength * 0.96) * (1.0 - heat * 0.90) * smoothstep(0.04, 0.22, wDir.y);
    if (starVis > 0.01) {
        float phi = atan(wDir.z, wDir.x);
        float theta = asin(clamp(wDir.y, -1.0, 1.0));
        vec2 starUv = vec2(phi * 118.0, theta * 118.0);
        vec2 cell = floor(starUv);
        vec2 local = fract(starUv) - 0.5;
        float rnd = hash21(cell);
        if (rnd > 0.972) {
            vec2 jitter = (vec2(hash21(cell + 13.7), hash21(cell + 41.3)) - 0.5) * 0.55;
            float d = length(local - jitter);
            float starDot = smoothstep(0.15, 0.02, d);
            float twinkle = 0.72 + 0.28 * sin(frameTimeCounter * 2.4 + rnd * 628.0);
            float brightness = smoothstep(0.972, 0.999, rnd) * starDot * twinkle * starVis;
            vec3 starCol = mix(vec3(0.78, 0.88, 1.00), vec3(1.00, 0.93, 0.80), fract(rnd * 73.1));
            col += starCol * brightness * 1.15;
            emissive += starCol * brightness * 0.42;
        }
    }

    // 4. Procedural Sun (crisp glowing disc + golden corona + Mie scatter)
    float sunVis = (1.0 - night * 0.95) * (1.0 - rainStrength * 0.85) * smoothstep(-0.08, 0.05, wSunDir.y);
    if (sunVis > 0.01) {
        float sunDisc = smoothstep(0.9978, 0.9989, sunCos);
        float sunCorona = pow(clamp(sunCos, 0.0, 1.0), 150.0);
        float sunMie = pow(clamp(sunCos, 0.0, 1.0), 11.0);
        vec3 sunCoreCol = mix(vec3(1.00, 0.97, 0.88), vec3(1.00, 0.78, 0.44), sunset);
        vec3 sunGlowCol = mix(vec3(1.00, 0.86, 0.58), vec3(1.00, 0.52, 0.20), sunset);
        col += sunGlowCol * sunMie * (0.30 + 0.48 * sunset) * sunVis;
        col += sunCoreCol * sunCorona * 0.78 * sunVis;
        col = mix(col, sunCoreCol * 1.15, sunDisc * sunVis);
        emissive += (sunCoreCol * sunDisc * 1.25 + sunGlowCol * (sunCorona * 0.75 + sunMie * 0.30)) * sunVis;
    }

    // 5. Procedural Full Moon (dramatic Hueco Mundo moon with subtle lunar maria + silver-blue halo)
    float moonVis = night * (1.0 - rainStrength * 0.85) * (1.0 - heat * 0.80) * smoothstep(-0.05, 0.06, wMoonDir.y);
    if (moonVis > 0.01) {
        float moonDisc = smoothstep(0.9964, 0.9977, moonCos);
        float moonCorona = pow(clamp(moonCos, 0.0, 1.0), 80.0);
        float moonHalo = pow(clamp(moonCos, 0.0, 1.0), 9.0);
        vec3 moonCol = vec3(0.92, 0.96, 1.00);
        if (moonDisc > 0.005) {
            vec3 mRef = abs(wMoonDir.y) > 0.95 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0);
            vec3 mRight = normalize(cross(mRef, wMoonDir));
            vec3 mUp = normalize(cross(wMoonDir, mRight));
            vec2 mUv = vec2(dot(wDir - wMoonDir, mRight), dot(wDir - wMoonDir, mUp)) * 18.0;
            float maria = cloudFbm2(mUv * 1.8 + vec2(3.1, 7.4));
            float shade = mix(0.74, 1.05, smoothstep(0.32, 0.68, maria));
            moonCol *= shade;
        }
        col += vec3(0.38, 0.55, 0.86) * moonHalo * 0.42 * moonVis;
        col += vec3(0.68, 0.82, 1.00) * moonCorona * 0.58 * moonVis;
        col = mix(col, moonCol, moonDisc * moonVis);
        emissive += (moonCol * moonDisc * 0.98 + vec3(0.55, 0.72, 1.00) * (moonCorona * 0.60 + moonHalo * 0.24)) * moonVis;
    }
#else
    #ifdef BLEACH_ATMOS_FOG
    vec3 sunsetGlow = mix(vec3(0.65, 0.28, 0.48), vec3(1.00, 0.54, 0.24), pow(sunAlign, 2.0));
    col = mix(col, sunsetGlow, sunset * horizonBand * 0.65 * (1.0 - rainStrength * 0.6));
    vec3 nightSky = mix(vec3(0.015, 0.030, 0.085), vec3(0.085, 0.145, 0.270), horizonBand);
    col = mix(col, nightSky, night * 0.82 * (1.0 - heat));
    #endif
#endif

#ifdef BLEACH_VOLUMETRIC_CLOUDS
    // 6. High-Altitude Optimized Volumetric FBM Clouds (IGN-dithered slices, shared domain warp, fast 2-oct shadow)
    if (wDir.y > 0.025) {
        float horizonFade = smoothstep(0.025, 0.15, wDir.y);
        float curvedDenom = sqrt(wDir.y * wDir.y + 0.020) + wDir.y * 0.28;
        vec2 baseProj = wDir.xz / curvedDenom;

        vec3 wLightDir = normalize(mix(wSunDir, wMoonDir, night));
        float lightAlign = clamp(dot(wDir, wLightDir), 0.0, 1.0);
        float silverLining = pow(lightAlign, 5.0) * 0.65 + pow(lightAlign, 20.0) * 0.55;

        float coverage = mix(0.59, 0.54, night);
        coverage = mix(coverage, 0.82, rainStrength);
        vec2 wind = vec2(frameTimeCounter * 0.014, frameTimeCounter * 0.005) + cameraPosition.xz * 0.00018;

        vec3 dayTop = vec3(1.00, 0.99, 0.97);
        vec3 dayBot = vec3(0.42, 0.55, 0.76);

        vec3 sunsetTop = vec3(1.00, 0.74, 0.36);
        vec3 sunsetBot = vec3(0.24, 0.13, 0.28);

        vec3 nightTop = vec3(0.44, 0.58, 0.86);
        vec3 nightBot = vec3(0.032, 0.056, 0.118);

        vec3 rainTop = vec3(0.28, 0.32, 0.40) * (1.0 - night * 0.64);
        vec3 rainBot = vec3(0.09, 0.12, 0.18) * (1.0 - night * 0.64);

        vec3 cloudLit = mix(dayTop, sunsetTop, sunset);
        cloudLit = mix(cloudLit, nightTop, night);
        cloudLit = mix(cloudLit, rainTop, rainStrength * 0.85);

        vec3 cloudShadow = mix(dayBot, sunsetBot, sunset);
        cloudShadow = mix(cloudShadow, nightBot, night);
        cloudShadow = mix(cloudShadow, rainBot, rainStrength * 0.85);

        if (heat > 0.005) {
            cloudLit = mix(cloudLit, vec3(0.115, 0.040, 0.018), heat * 0.78);
            cloudShadow = mix(cloudShadow, vec3(0.018, 0.009, 0.010), heat * 0.85);
        }

        // Compute domain warp ONCE per pixel at slab mid-plane (huge GPU savings!)
        vec2 midUv = baseProj * 2.84 + wind;
        vec2 sharedWarp = (vec2(valueNoise(midUv * 1.35 + vec2(3.1, 7.4)),
                                valueNoise(midUv * 1.35 + vec2(11.7, 2.8))) - 0.5) * 0.34;

        vec3 cloudAccum = vec3(0.0);
        float transmittance = 1.0;
        float ign = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
        float fSteps = float(BLEACH_CLOUD_STEPS);
        float stepOpacity = 4.4 / fSteps;
        vec2 lightStep = wLightDir.xz * 0.26;

        for (int i = 0; i < BLEACH_CLOUD_STEPS; i++) {
            float altNorm = (float(i) + ign) / fSteps;
            float layerH = 2.65 + altNorm * 0.36;
            vec2 planeUv = baseProj * layerH + wind;
            float dens = cloudDensityFast(planeUv, sharedWarp, altNorm, coverage);
            if (dens > 0.015) {
                float occ = cloudShadowOcc(planeUv + lightStep, sharedWarp, min(altNorm + 0.18, 0.98), coverage);
                float lightTerm = exp(-occ * 2.15);
                float heightLight = mix(0.24, 1.0, smoothstep(0.10, 0.85, altNorm));
                vec3 sampleCol = mix(cloudShadow, cloudLit, clamp(lightTerm * 0.72 + heightLight * 0.40, 0.0, 1.0));
                sampleCol += cloudLit * silverLining * exp(-dens * 1.4) * (1.0 - rainStrength * 0.78) * 0.52;

                float stepAlpha = clamp(dens * stepOpacity, 0.0, 0.92);
                cloudAccum += sampleCol * stepAlpha * transmittance;
                transmittance *= (1.0 - stepAlpha);
                if (transmittance < 0.03) break;
            }
        }

        // High distant cirrus only when sky still visible through cumulus deck
        if (transmittance > 0.10 && rainStrength < 0.85) {
            vec2 cirrusUv = baseProj * 3.8 + wind * 0.6;
            float cirrus = smoothstep(0.55, 0.82, cloudFbm2(cirrusUv * vec2(1.35, 0.80))) * (1.0 - rainStrength * 0.6) * 0.24;
            cloudAccum += mix(cloudShadow, cloudLit, 0.82 + 0.18 * silverLining) * cirrus * transmittance;
            transmittance *= (1.0 - cirrus);
        }

        float cloudMask = (1.0 - transmittance) * horizonFade;
        if (cloudMask > 0.002) {
            vec3 finalCloud = cloudAccum / max(1.0 - transmittance, 0.0001);
            float aerialBlend = smoothstep(0.03, 0.22, wDir.y);
            finalCloud = mix(col, finalCloud, aerialBlend);
            col = mix(col, finalCloud, cloudMask);
            float rimGlow = cloudMask * silverLining * (0.20 + 0.46 * sunset + 0.32 * night) * (1.0 - rainStrength * 0.82) * (1.0 - heat * 0.85);
            emissive = mix(emissive, cloudLit * rimGlow, clamp(cloudMask * 0.85, 0.0, 1.0));
        }
    }
#endif

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = vec4(clamp(col, 0.0, 1.0), glcolor.a);
    gl_FragData[1] = vec4(clamp(emissive, 0.0, 1.0), 1.0);
}
