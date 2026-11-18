#version 150 core

in vec3 vColor;
in vec2 vUV;

uniform sampler2D uSceneTex;
uniform sampler2D uDepthTex;
uniform float uNear;
uniform float uFar;
uniform float uFogStart;
uniform float uFogEnd;
uniform float uFogDensity;
uniform vec3 uFogColorWarm;
uniform vec3 uFogColorCold;

out vec4 fragColor;

float linearizeDepth(float d, float zNear, float zFar) {
    float zNdc = d * 2.0 - 1.0;
    return (2.0 * zNear * zFar) / (zFar + zNear - zNdc * (zFar - zNear));
}

void main() {
    vec3 sceneLinear = pow(max(texture(uSceneTex, vUV).rgb, vec3(0.0)), vec3(2.2));
    float rawDepth = texture(uDepthTex, vUV).r;
    float dist = linearizeDepth(rawDepth, uNear, uFar);

    vec3 resultLinear;
    if (vUV.x < 0.5) {
        // Config A (Esquerda): Fog linear / smoothstep (Soul Society tarde dourada)
        float fogFactor = smoothstep(uFogStart, uFogEnd, dist);
        resultLinear = mix(sceneLinear, pow(uFogColorWarm, vec3(2.2)), fogFactor);
    } else {
        // Config B (Direita): Fog exponencial ao quadrado exp2 + gradiente vertical (Hueco Mundo / noite espiritual)
        float heightFactor = clamp(1.2 - vUV.y * 0.9, 0.3, 1.0);
        float d = max(0.0, dist - uFogStart * 0.5) * uFogDensity * heightFactor;
        float fogFactor = clamp(1.0 - exp2(-d * d), 0.0, 1.0);
        resultLinear = mix(sceneLinear, pow(uFogColorCold, vec3(2.2)), fogFactor);
    }

    vec3 outSrgb = pow(max(resultLinear, vec3(0.0)), vec3(1.0 / 2.2));
    float divider = 1.0 - smoothstep(0.0, 0.003, abs(vUV.x - 0.5));
    fragColor = vec4(mix(outSrgb, vec3(1.0), divider), 1.0);
}
