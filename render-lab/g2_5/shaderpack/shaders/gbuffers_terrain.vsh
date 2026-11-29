#version 120

#define BLEACH_WIND_ANIM

attribute vec4 mc_Entity;
attribute vec2 mc_midTexCoord;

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

#include "/lib/bleach_wind.glsl"

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    viewNormal = normalize(gl_NormalMatrix * gl_Normal);

    vec4 vpos = gl_ModelViewMatrix * gl_Vertex;

#ifdef BLEACH_WIND_ANIM
    int blockId = int(mc_Entity.x + 0.5);
    if (blockId >= 10001 && blockId <= 10003) {
        vec3 worldFeet = (gbufferModelViewInverse * vpos).xyz;
        float distFade = 1.0 - smoothstep(44.0, 78.0, length(worldFeet));
        if (distFade > 0.01) {
            vec3 wp = worldFeet + cameraPosition;
            float t = frameTimeCounter;
            vec2 wDir = bleachWindDir(t);
            vec2 wPerp = vec2(-wDir.y, wDir.x);
            float gustFront = bleachLocalGustFront(wp, wDir, t, rainStrength, thunderStrength);

            if (blockId == 10001) {
                // Tree leaves: directional canopy lean during traveling gusts + crisp high-frequency leaf rustle
                float rustle1 = sin(t * 2.6 + wp.x * 0.92 + wp.y * 0.74 + wp.z * 0.85);
                float rustle2 = cos(t * 3.4 + wp.z * 1.15 - wp.x * 0.68);
                float lean = 0.040 * gustFront * distFade;
                float flutter = 0.016 * (0.5 + gustFront * 0.7) * distFade;
                vec2 disp = wDir * (lean + rustle1 * flutter) + wPerp * (rustle2 * flutter * 0.75);
                worldFeet.x += disp.x;
                worldFeet.z += disp.y;
                worldFeet.y += sin(t * 3.1 + wp.x * 1.2 + wp.z * 1.0) * flutter * 0.55;
            } else if (blockId == 10002) {
                // Ground plants, grass, flowers & crops: anchored at roots, bending directionally as gusts sweep past
                float topMask = texcoord.y < mc_midTexCoord.y ? 1.0 : 0.0;
                if (topMask > 0.5) {
                    float flutter = sin(t * 3.2 + dot(wp.xz, wDir) * 1.4 + dot(wp.xz, wPerp) * 0.9);
                    float bend = (0.072 * gustFront + 0.020 * flutter * (0.4 + gustFront * 0.6)) * distFade;
                    float side = 0.016 * cos(t * 2.4 + wp.x * 1.1 - wp.z * 0.9) * (0.5 + gustFront * 0.5) * distFade;
                    vec2 disp = wDir * bend + wPerp * side;
                    worldFeet.x += disp.x;
                    worldFeet.z += disp.y;
                    // Natural slight dip downward when bent strongly by a gust
                    worldFeet.y -= clamp(bend * 0.18, 0.0, 0.045);
                }
            } else if (blockId == 10003) {
                // Hanging vines & roots: directional pendulum drift with gusts
                float swing = (0.042 * gustFront + 0.016 * sin(t * 2.1 + wp.y * 0.9 + dot(wp.xz, wDir))) * distFade;
                vec2 disp = wDir * swing + wPerp * (0.012 * cos(t * 1.9 + wp.z * 0.8) * distFade);
                worldFeet.x += disp.x;
                worldFeet.z += disp.y;
            }
            vpos = gbufferModelView * vec4(worldFeet, 1.0);
        }
    }
#endif

    gl_Position = gl_ProjectionMatrix * vpos;
    viewPos = vpos.xyz;
}
