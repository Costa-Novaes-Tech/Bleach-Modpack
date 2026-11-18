#version 150 core

in vec3 vColor;
in vec2 vUV;

uniform sampler2D uInputTex;
uniform vec2 uTexelSize;
uniform vec2 uDirection;

out vec4 fragColor;

void main() {
    // Filtro Gaussiano 5-tap otimizado / separavel (usado em full-res e half-res)
    vec2 off1 = uDirection * uTexelSize * 1.3846153846;
    vec2 off2 = uDirection * uTexelSize * 3.2307692308;

    vec3 sum = texture(uInputTex, vUV).rgb * 0.2270270270;
    sum += texture(uInputTex, vUV + off1).rgb * 0.3162162162;
    sum += texture(uInputTex, vUV - off1).rgb * 0.3162162162;
    sum += texture(uInputTex, vUV + off2).rgb * 0.0702702703;
    sum += texture(uInputTex, vUV - off2).rgb * 0.0702702703;

    fragColor = vec4(sum, 1.0);
}
