#version 120

varying vec2 texcoord;
varying vec4 glcolor;

#include "/lib/bleach_shadow.glsl"

void main() {
    vec4 clipPos = gl_ProjectionMatrix * (gl_ModelViewMatrix * gl_Vertex);
    clipPos.xy = bleachDistortShadow(clipPos.xy);
    clipPos.z *= 0.2;
    gl_Position = clipPos;
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor = gl_Color;
}
