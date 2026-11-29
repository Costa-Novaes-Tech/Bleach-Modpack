#version 120

#define BLEACH_WIND_ANIM

uniform float frameTimeCounter;
uniform float rainStrength;
uniform float thunderStrength;
uniform mat4 gbufferModelView;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 viewPos;

#include "/lib/bleach_wind.glsl"

void main() {
    // Keep rain/snow strictly in Minecraft's native weather ModelView space so columns never shift or cull across chunks
    vec4 vpos = gl_ModelViewMatrix * gl_Vertex;
#ifdef BLEACH_WIND_ANIM
    vec2 wDir = bleachWindDir(frameTimeCounter);
    float gust = bleachGlobalGust(frameTimeCounter, rainStrength, thunderStrength);
    // Subtle directional slant applied purely as a rotated view-space offset (zero matrix round-trip!)
    float slant = clamp(gl_Vertex.y * 0.032, -0.42, 0.42) * clamp(gust * 0.55, 0.08, 0.95);
    vec3 worldOffset = vec3(wDir.x * slant, 0.0, wDir.y * slant);
    vpos.xyz += mat3(gbufferModelView) * worldOffset;
#endif
    gl_Position = gl_ProjectionMatrix * vpos;
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    viewPos = vpos.xyz;
}
