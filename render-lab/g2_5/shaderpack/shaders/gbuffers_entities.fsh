#version 120

#define BLEACH_WARM_LIGHTS
#define BLEACH_SHADOWS
#define BLEACH_SHADOW_SAMPLER

uniform sampler2D texture;
uniform sampler2D lightmap;
uniform vec4 entityColor;
uniform float alphaTestRef;
uniform int worldTime;
uniform float rainStrength;
uniform vec3 fogColor;
uniform vec3 shadowLightPosition;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 viewNormal;
varying vec3 viewPos;

#include "/lib/bleach_time.glsl"
#include "/lib/bleach_shadow.glsl"

void main() {
    vec4 color = texture2D(texture, texcoord) * glcolor;
    if (color.a < alphaTestRef) {
        discard;
    }

    vec3 lm = texture2D(lightmap, lmcoord).rgb;
    color.rgb *= lm;

#ifdef BLEACH_WARM_LIGHTS
    float blockLight = clamp((lmcoord.x - 0.03125) / 0.9375, 0.0, 1.0);
    float skyLight = clamp((lmcoord.y - 0.03125) / 0.9375, 0.0, 1.0);
    float heat = bleachHeatFactor(fogColor, worldTime);
    vec3 skyTint = bleachAmbientSkyTint(worldTime, rainStrength);

    float shadow = 1.0;
#ifdef BLEACH_SHADOWS
    vec3 nrm = normalize(viewNormal);
    float ndl = clamp(dot(nrm, normalize(shadowLightPosition)), 0.0, 1.0);
    shadow = bleachSampleShadow(viewPos, nrm, ndl, skyLight, rainStrength);
    // Keep characters & Bankai summons readable while still grounding them in real scene shadows
    float entShadow = mix(0.74, 1.06, shadow * mix(0.65, 1.0, ndl));
    entShadow = mix(entShadow, 1.0, clamp(blockLight * 1.2, 0.0, 1.0));
    color.rgb *= mix(1.0, entShadow, skyLight);
#endif

    color.rgb *= mix(vec3(1.0), skyTint, skyLight * 0.28);
    color.rgb *= mix(vec3(1.0), vec3(1.16, 0.92, 0.68), pow(blockLight, 1.8) * 0.45);
    if (heat > 0.005) {
        color.rgb *= mix(vec3(1.0), vec3(1.18, 0.88, 0.66), heat * 0.35);
    }
#endif

    color.rgb = mix(color.rgb, entityColor.rgb, entityColor.a);

    float luma = dot(color.rgb, vec3(0.2126, 0.7152, 0.0722));
    float blockFull = smoothstep(0.92, 1.0, lmcoord.x);
    vec3 emissive = color.rgb * blockFull * smoothstep(0.68, 1.0, luma) * 0.35;

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = vec4(clamp(color.rgb, 0.0, 1.0), color.a);
    gl_FragData[1] = vec4(clamp(emissive, 0.0, 1.0), color.a);
}
