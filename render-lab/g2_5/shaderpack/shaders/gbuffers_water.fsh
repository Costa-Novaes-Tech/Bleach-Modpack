#version 120

#define BLEACH_WATER_EFFECT
#define BLEACH_SHADOWS
#define BLEACH_SHADOW_SAMPLER

uniform sampler2D texture;
uniform sampler2D lightmap;
uniform int worldTime;
uniform float rainStrength;
uniform float frameTimeCounter;
uniform vec3 fogColor;
uniform vec3 sunPosition;
uniform vec3 moonPosition;
uniform vec3 shadowLightPosition;
uniform vec3 upPosition;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 viewNormal;
varying vec3 viewPos;
varying vec3 worldPos;

#include "/lib/bleach_time.glsl"
#include "/lib/bleach_shadow.glsl"

void main() {
    vec4 base = texture2D(texture, texcoord) * glcolor;
    vec3 lm = texture2D(lightmap, lmcoord).rgb;
    vec3 color = base.rgb * lm;
    float alpha = base.a;
    vec3 emissive = vec3(0.0);

#ifdef BLEACH_WATER_EFFECT
    float sunset = bleachSunsetFactor(worldTime);
    float night = bleachNightFactor(worldTime);
    float heat = bleachHeatFactor(fogColor, worldTime);
    float blockLight = clamp((lmcoord.x - 0.03125) / 0.9375, 0.0, 1.0);
    float skyLight = clamp((lmcoord.y - 0.03125) / 0.9375, 0.0, 1.0);

    float t = frameTimeCounter * 1.35;
    float w1 = sin(worldPos.x * 2.7 + t) * cos(worldPos.z * 2.3 - t * 0.8);
    float w2 = sin((worldPos.x + worldPos.z) * 4.4 - t * 1.4) * 0.5;
    float ripple = (w1 + w2) * (0.045 + rainStrength * 0.035);

    vec3 nrm = normalize(viewNormal + vec3(ripple, 0.0, ripple * 0.8));
    vec3 viewDir = normalize(-viewPos);
    vec3 celestialDir = normalize(shadowLightPosition);
    float ndl = clamp(dot(normalize(viewNormal), celestialDir), 0.0, 1.0);

    float shadow = 1.0;
#ifdef BLEACH_SHADOWS
    shadow = bleachSampleShadow(viewPos, normalize(viewNormal), ndl, skyLight, rainStrength);
#endif

    float ndv = clamp(dot(nrm, viewDir), 0.0, 1.0);
    float fresnel = clamp(0.06 + 0.88 * pow(1.0 - ndv, 3.6), 0.0, 0.92);

    vec3 dayRefl = vec3(0.36, 0.64, 0.92);
    vec3 sunsetRefl = vec3(0.96, 0.48, 0.30);
    vec3 nightRefl = vec3(0.08, 0.16, 0.32);
    vec3 skyRefl = mix(dayRefl, sunsetRefl, sunset);
    skyRefl = mix(skyRefl, nightRefl, night);
    skyRefl = mix(skyRefl, vec3(0.16, 0.22, 0.32), rainStrength * 0.55);
    if (heat > 0.005) {
        skyRefl = mix(skyRefl, vec3(0.86, 0.34, 0.10), heat * 0.85);
    }

    vec3 waterBody = mix(color * vec3(0.64, 0.84, 0.96) * mix(0.68, 1.04, shadow), skyRefl, fresnel * (0.36 + 0.56 * skyLight));

    vec3 halfVec = normalize(celestialDir + viewDir);
    float spec = pow(clamp(dot(nrm, halfVec), 0.0, 1.0), 54.0) * (1.0 - rainStrength * 0.78) * skyLight * shadow;
    vec3 specCol = mix(vec3(1.00, 0.94, 0.76), vec3(0.76, 0.88, 1.00), night);
    specCol = mix(specCol, vec3(1.00, 0.62, 0.26), sunset);

    float lanternShimmer = pow(blockLight, 1.65) * (0.55 + 0.45 * abs(w1 + w2));
    vec3 lanternRefl = vec3(1.16, 0.68, 0.26) * lanternShimmer * (0.32 + 0.50 * night + 0.26 * sunset);

    color = waterBody + specCol * spec * 1.05 + lanternRefl;
    emissive = (specCol * spec * 0.65 + lanternRefl * 0.65);
    alpha = clamp(mix(base.a, 0.88, fresnel * 0.55), 0.45, 0.95);
#endif

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = vec4(clamp(color, 0.0, 1.0), alpha);
    gl_FragData[1] = vec4(clamp(emissive, 0.0, 1.0), alpha);
}
