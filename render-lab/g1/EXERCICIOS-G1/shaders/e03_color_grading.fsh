#version 150 core

in vec3 vColor;
in vec2 vUV;

uniform sampler2D uSceneTex;
uniform float uExposure;
uniform float uContrast;
uniform float uSaturation;
uniform vec3 uColorTint;

out vec4 fragColor;

// Conversao aproximada sRGB -> Linear e Linear -> sRGB
vec3 srgbToLinear(vec3 c) {
    return pow(max(c, vec3(0.0)), vec3(2.2));
}

vec3 linearToSrgb(vec3 c) {
    return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2));
}

// Curva de tonemapping simples (Reinhard modificado)
vec3 tonemapReinhard(vec3 x) {
    return x / (1.0 + x);
}

void main() {
    vec3 srgbIn = texture(uSceneTex, vUV).rgb;
    if (vUV.x < 0.5) {
        // Metade esquerda: Cena base sem color grading (referencia)
        fragColor = vec4(srgbIn, 1.0);
        return;
    }

    // Metade direita: Pipeline correto em espaco linear
    vec3 linearCol = srgbToLinear(srgbIn);

    // 1. Exposicao em espaco linear (EV stops: 2^uExposure)
    linearCol *= exp2(uExposure);

    // 2. Luminancia Rec.709 em espaco linear e ajuste de saturacao
    float luma = dot(linearCol, vec3(0.2126, 0.7152, 0.0722));
    linearCol = mix(vec3(luma), linearCol, uSaturation);

    // 3. Tint estetico (ex: atmosfera Bleach) e contraste em torno do cinza medio linear (0.18)
    linearCol *= uColorTint;
    linearCol = max(vec3(0.0), (linearCol - 0.18) * uContrast + 0.18);

    // 4. Tonemapping + retorno para sRGB
    vec3 mapped = tonemapReinhard(linearCol);
    vec3 outSrgb = linearToSrgb(mapped);

    float divider = 1.0 - smoothstep(0.0, 0.003, abs(vUV.x - 0.5));
    fragColor = vec4(mix(outSrgb, vec3(1.0), divider), 1.0);
}
