#version 150 core

in vec3 vColor;
in vec2 vUV;

uniform sampler2D uBaseTex;
uniform sampler2D uBlurFullTex;
uniform sampler2D uBlurHalfTex;
uniform float uBloomStrength;

out vec4 fragColor;

void main() {
    vec3 base = texture(uBaseTex, vUV).rgb * 0.28;
    // Esquerda: Bloom de blur em resolucao cheia (512x512 - raio curto, 16x mais caro)
    // Direita: Bloom de blur com downsampling 1/4x1/4 (128x128 - halo amplo, 16x mais leve)
    float bloomMask = (vUV.x < 0.5)
        ? texture(uBlurFullTex, vUV).r
        : texture(uBlurHalfTex, vUV).r;

    vec3 bloom = vec3(0.15, 0.85, 1.00) * bloomMask * uBloomStrength;
    vec3 combined = base + bloom;
    vec3 mapped = combined / (1.0 + combined);
    float divider = 1.0 - smoothstep(0.0, 0.003, abs(vUV.x - 0.5));
    fragColor = vec4(mix(mapped, vec3(1.0, 0.9, 0.2), divider), 1.0);
}
