#version 120

#define BLEACH_WIND_ANIM

uniform float frameTimeCounter;
uniform float rainStrength;
uniform float thunderStrength;
uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform vec3 cameraPosition;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 viewNormal;
varying vec3 viewPos;
varying vec3 worldPos;

#include "/lib/bleach_wind.glsl"

void main() {
    vec4 vpos = gl_ModelViewMatrix * gl_Vertex;
    vec3 worldFeet = (gbufferModelViewInverse * vpos).xyz;
    vec3 wp = worldFeet + cameraPosition;

#ifdef BLEACH_WIND_ANIM
    // Directional water surface waves driven by the shared wind direction & gusts
    float topFrac = fract(wp.y);
    float surfaceMask = smoothstep(0.05, 0.25, topFrac) * (1.0 - smoothstep(0.95, 0.995, topFrac));
    float distFade = 1.0 - smoothstep(38.0, 72.0, length(worldFeet));
    if (surfaceMask > 0.01 && distFade > 0.01) {
        float t = frameTimeCounter;
        vec2 wDir = bleachWindDir(t);
        vec2 wPerp = vec2(-wDir.y, wDir.x);
        float gust = bleachLocalGustFront(wp, wDir, t, rainStrength, thunderStrength);
        float along = dot(wp.xz, wDir);
        float across = dot(wp.xz, wPerp);
        float w = sin(along * 2.10 - t * 2.45) * cos(across * 1.15 + t * 0.65)
                + 0.42 * sin(along * 3.60 - t * 3.30 + across * 0.85);
        float amp = (0.014 + 0.022 * gust) * surfaceMask * distFade;
        worldFeet.y += w * amp;
        wp.y += w * amp;
        vpos = gbufferModelView * vec4(worldFeet, 1.0);
    }
#endif

    gl_Position = gl_ProjectionMatrix * vpos;
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    viewNormal = normalize(gl_NormalMatrix * gl_Normal);
    viewPos = vpos.xyz;
    worldPos = wp;
}
