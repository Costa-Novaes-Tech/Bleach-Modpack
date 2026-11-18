#version 150 core

in vec3 vColor;
in vec2 vUV;

uniform vec3 uTint;
uniform float uMixFactor;

out vec4 fragColor;

void main() {
    // Interpolacao baricentrica de vColor combinada com gradiente UV controlado
    vec3 uvPattern = vec3(vUV.x, vUV.y, 1.0 - 0.5 * (vUV.x + vUV.y));
    vec3 blended = mix(vColor, uvPattern * uTint, clamp(uMixFactor, 0.0, 1.0));
    fragColor = vec4(blended, 1.0);
}
