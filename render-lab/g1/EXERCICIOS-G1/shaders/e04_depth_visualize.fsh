#version 150 core

in vec3 vColor;
in vec2 vUV;

uniform sampler2D uDepthTex;
uniform float uNear;
uniform float uFar;

out vec4 fragColor;

float linearizeDepth(float d, float zNear, float zFar) {
    float zNdc = d * 2.0 - 1.0; // [0,1] -> [-1,1]
    return (2.0 * zNear * zFar) / (zFar + zNear - zNdc * (zFar - zNear));
}

void main() {
    float rawDepth = texture(uDepthTex, vUV).r;
    float linDepth = linearizeDepth(rawDepth, uNear, uFar);
    float normLinDepth = clamp((linDepth - uNear) / (uFar - uNear), 0.0, 1.0);

    // Esquerda: raw depth nao-linear (saturado perto de 1.0)
    // Direita: depth linearizado normalizado [0, 1]
    float vis = (vUV.x < 0.5) ? rawDepth : normLinDepth;
    vec3 col = vec3(vis);

    float divider = 1.0 - smoothstep(0.0, 0.003, abs(vUV.x - 0.5));
    fragColor = vec4(mix(col, vec3(0.2, 0.9, 1.0), divider), 1.0);
}
