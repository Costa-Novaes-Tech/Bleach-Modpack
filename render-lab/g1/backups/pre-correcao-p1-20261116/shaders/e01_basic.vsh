#version 150 core

in vec3 aPos;
in vec3 aColor;
in vec2 aUV;

uniform mat4 uModelViewProj;

out vec3 vColor;
out vec2 vUV;

void main() {
    gl_Position = uModelViewProj * vec4(aPos, 1.0);
    vColor = aColor;
    vUV = aUV;
}
