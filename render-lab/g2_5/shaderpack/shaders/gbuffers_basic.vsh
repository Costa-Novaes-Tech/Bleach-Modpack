#version 120

uniform vec3 cameraPosition;
uniform mat4 gbufferModelViewInverse;

varying vec4 glcolor;
varying vec3 worldPos;
varying float viewDist;

void main() {
    vec4 viewPos = gl_ModelViewMatrix * gl_Vertex;
    gl_Position = gl_ProjectionMatrix * viewPos;
    glcolor = gl_Color;
    viewDist = length(viewPos.xyz);
    worldPos = (gbufferModelViewInverse * viewPos).xyz + cameraPosition;
}
