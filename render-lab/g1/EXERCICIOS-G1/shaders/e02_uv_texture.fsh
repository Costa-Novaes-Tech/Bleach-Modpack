#version 150 core

in vec3 vColor;
in vec2 vUV;

uniform sampler2D uTexNearest;
uniform sampler2D uTexLinear;
uniform vec2 uUvScale;
uniform vec2 uUvOffset;

out vec4 fragColor;

void main() {
    // Metade esquerda: GL_NEAREST (pixel art nitida estilo Minecraft)
    // Metade direita: GL_LINEAR (filtragem bilinear borrando baixa resolucao)
    vec2 transformedUV = vUV * uUvScale + uUvOffset;
    vec4 sampleColor = (vUV.x < 0.5)
        ? texture(uTexNearest, transformedUV)
        : texture(uTexLinear, transformedUV);

    // Linha divisoria central para comparacao A/B
    float divider = 1.0 - smoothstep(0.0, 0.003, abs(vUV.x - 0.5));
    vec3 finalRgb = mix(sampleColor.rgb, vec3(1.0, 0.85, 0.2), divider);
    fragColor = vec4(finalRgb, 1.0);
}
