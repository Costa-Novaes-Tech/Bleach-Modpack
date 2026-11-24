#version 120

#define BLEACH_WARM_LIGHTS
#define BLEACH_ATMOS_FOG
#define BLEACH_SHADOWS
#define BLEACH_SHADOW_SAMPLER

uniform sampler2D texture;
uniform sampler2D lightmap;
uniform float alphaTestRef;
uniform int worldTime;
uniform float rainStrength;
uniform float wetness;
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

#include "/lib/bleach_time.glsl"
#include "/lib/bleach_shadow.glsl"

void main() {
    vec4 albedo = texture2D(texture, texcoord) * glcolor;
    if (albedo.a < alphaTestRef) {
        discard;
    }

    vec3 lm = texture2D(lightmap, lmcoord).rgb;
    float blockLight = clamp((lmcoord.x - 0.03125) / 0.9375, 0.0, 1.0);
    float skyLight = clamp((lmcoord.y - 0.03125) / 0.9375, 0.0, 1.0);
    vec3 color = albedo.rgb * lm;
    vec3 emissive = vec3(0.0);

#ifdef BLEACH_WARM_LIGHTS
    float sunset = bleachSunsetFactor(worldTime);
    float night = bleachNightFactor(worldTime);
    float heat = bleachHeatFactor(fogColor, worldTime);

    vec3 nrm = normalize(viewNormal);
    vec3 lightDir = normalize(shadowLightPosition);
    float ndl = clamp(dot(nrm, lightDir), 0.0, 1.0);
    float upFace = clamp(dot(nrm, normalize(upPosition)), 0.0, 1.0);

    // Real directional Sun & Moon shadows (9-tap PCF)
    float shadow = 1.0;
#ifdef BLEACH_SHADOWS
    shadow = bleachSampleShadow(viewPos, nrm, ndl, skyLight, rainStrength);
#endif
    // Smoothly darken surfaces facing away from the celestial light as well as occluded shadow receivers
    float directFactor = smoothstep(0.0, 0.22, ndl) * shadow;

    vec3 skyTint = bleachAmbientSkyTint(worldTime, rainStrength);
    vec3 directCol = bleachDirectLightColor(worldTime, rainStrength);
    // Richer Sun & Moon sculptural contrast: sunlit/moonlit facets glow while shadowed undersides stay cool and deep
    float shadowDarkness = mix(0.60, 0.56, night);
    shadowDarkness = mix(shadowDarkness, 0.78, rainStrength);
    vec3 skyFill = skyTint * mix(shadowDarkness, shadowDarkness + 0.14, upFace);
    vec3 directBoost = directCol * (0.46 + 0.22 * sunset + 0.14 * night) * directFactor;
    vec3 lightingMult = skyFill + directBoost;

    // Preserve blocklight clarity inside shadows (lanterns & torches warm up shadowed interiors & eaves!)
    float shadowProtect = clamp(blockLight * 1.15, 0.0, 1.0);
    vec3 finalSkyMult = mix(lightingMult, max(lightingMult, vec3(0.95)), shadowProtect);
    vec3 skyDriven = color * mix(vec3(1.0), finalSkyMult, skyLight * (0.72 + 0.22 * night + 0.16 * sunset));

    // Subtle warm bounce from Ryujin Jakka Bankai heat across the ground/walls
    if (heat > 0.005) {
        skyDriven *= mix(vec3(1.0), vec3(1.24, 0.86, 0.58), heat * 0.55 * skyLight);
    }

    // Warm golden-amber blocklight for lanterns/torches/fire, while preserving cool cyan-white emissives (sea_lantern / Las Noches)
    float warmFactor = pow(blockLight, 1.48);
    float coolEmissive = smoothstep(0.02, 0.14, albedo.b - albedo.r * 0.96);
    vec3 warmPalette = mix(vec3(1.30, 0.86, 0.44), vec3(0.76, 0.94, 1.26), coolEmissive);
    vec3 warmTint = mix(vec3(1.0), warmPalette, warmFactor * (0.48 + 0.46 * night + 0.32 * sunset));
    color = skyDriven * warmTint;
    vec3 glowBoostCol = mix(vec3(1.16, 0.68, 0.24), vec3(0.68, 0.88, 1.20), coolEmissive);
    color += albedo.rgb * glowBoostCol * pow(blockLight, 3.0) * (0.16 + 0.22 * night);

    // Subtle wet stone/wood specular sheen in rain on upward-facing surfaces
    float wet = max(rainStrength, wetness) * skyLight * smoothstep(0.55, 0.92, upFace);
    if (wet > 0.01) {
        vec3 viewDir = normalize(-viewPos);
        vec3 halfVec = normalize(lightDir + viewDir);
        float spec = pow(clamp(dot(nrm, halfVec), 0.0, 1.0), 28.0) * wet * mix(0.35, 1.0, shadow);
        color = mix(color, color * 0.82, wet * 0.45);
        color += mix(vec3(0.55, 0.68, 0.92), vec3(1.00, 0.72, 0.42), warmFactor) * spec * 0.45;
        color += vec3(1.00, 0.65, 0.28) * warmFactor * wet * 0.10;
    }

    // Emissive bloom contribution for bright light sources (lanterns, ochre_froglight, sea_lantern, fire)
    float srcMask = smoothstep(0.82, 0.98, blockLight);
    float luma = dot(albedo.rgb, vec3(0.2126, 0.7152, 0.0722));
    emissive = color * srcMask * smoothstep(0.42, 0.92, luma) * 0.95;
#endif

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = vec4(clamp(color, 0.0, 1.0), albedo.a);
    gl_FragData[1] = vec4(clamp(emissive, 0.0, 1.0), albedo.a);
}
