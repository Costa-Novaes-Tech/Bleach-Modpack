// Shared Bleach G3-Proto time-of-day atmospheric & Bankai heat helpers (GLSL 120)
// worldTime: 0 = sunrise/morning, 6000 = noon, 12500 = sunset, 18000 = midnight

float bleachSunsetFactor(int wt) {
    float t = float(wt);
    float dusk = smoothstep(11100.0, 12450.0, t) * (1.0 - smoothstep(12950.0, 13950.0, t));
    float dawn = smoothstep(22400.0, 23350.0, t) + (1.0 - smoothstep(100.0, 950.0, t)) * step(t, 1200.0);
    return clamp(dusk + dawn * 0.78, 0.0, 1.0);
}

float bleachNightFactor(int wt) {
    float t = float(wt);
    return smoothstep(12750.0, 14100.0, t) * (1.0 - smoothstep(22000.0, 23400.0, t));
}

// Detects Ryujin Jakka Bankai's warm orange ComputeFogColor without false positives on normal day/sunset/night.
float bleachHeatFactor(vec3 fCol, int wt) {
    float night = bleachNightFactor(wt);
    float nightHeat = smoothstep(0.03, 0.14, fCol.r - fCol.b) * night;
    float dayHeat = smoothstep(0.24, 0.42, fCol.r - fCol.b) * smoothstep(0.36, 0.14, fCol.b) * (1.0 - night);
    return clamp(max(nightHeat, dayHeat), 0.0, 1.0);
}

vec3 bleachAmbientSkyTint(int wt, float rain) {
    float sunset = bleachSunsetFactor(wt);
    float night = bleachNightFactor(wt);
    vec3 dayTint = vec3(0.95, 0.99, 1.06);
    vec3 sunsetTint = vec3(1.16, 0.80, 0.72);
    vec3 nightTint = vec3(0.56, 0.72, 1.12);
    vec3 rainTint = vec3(0.68, 0.76, 0.92);
    vec3 base = mix(dayTint, sunsetTint, sunset);
    base = mix(base, nightTint, night);
    return mix(base, rainTint, rain * 0.58);
}

vec3 bleachDirectLightColor(int wt, float rain) {
    float sunset = bleachSunsetFactor(wt);
    float night = bleachNightFactor(wt);
    vec3 daySun = vec3(1.12, 1.06, 0.96);
    vec3 sunsetSun = vec3(1.36, 0.76, 0.42);
    vec3 nightMoon = vec3(0.72, 0.86, 1.24);
    vec3 col = mix(daySun, sunsetSun, sunset);
    col = mix(col, nightMoon, night);
    return mix(col, vec3(0.78, 0.84, 0.94), rain * 0.72);
}

vec3 bleachFogTint(int wt, float rain) {
    float sunset = bleachSunsetFactor(wt);
    float night = bleachNightFactor(wt);
    vec3 dayFog = vec3(0.64, 0.80, 0.98);
    vec3 sunsetFog = vec3(0.94, 0.48, 0.32);
    vec3 nightFog = vec3(0.08, 0.13, 0.24);
    vec3 rainFog = vec3(0.14, 0.19, 0.28);
    vec3 col = mix(dayFog, sunsetFog, sunset);
    col = mix(col, nightFog, night);
    return mix(col, rainFog, rain * 0.68);
}
