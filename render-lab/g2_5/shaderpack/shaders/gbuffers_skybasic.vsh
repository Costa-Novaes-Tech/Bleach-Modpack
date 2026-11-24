#version 120

uniform mat4 gbufferModelViewInverse;

varying vec4 glcolor;
varying vec3 rawViewPos;
varying vec3 rawWorldDir;

void main() {
    vec4 viewPos = gl_ModelViewMatrix * gl_Vertex;
    gl_Position = gl_ProjectionMatrix * viewPos;
    // IMPORTANT: Keep un-normalized in vertex shader so perspective-correct interpolation
    // across Minecraft's large flat sky-dome triangles stays 100% ray-accurate!
    rawViewPos = viewPos.xyz;
    rawWorldDir = (gbufferModelViewInverse * vec4(viewPos.xyz, 0.0)).xyz;
    glcolor = gl_Color;
}
