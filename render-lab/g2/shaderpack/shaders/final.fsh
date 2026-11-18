#version 120

#define COLOR_EFFECT
#define BLEACH_EXPOSURE 1.08 // [1.00 1.03 1.08 1.13 1.18]
#define BLEACH_SATURATION 1.12 // [1.00 1.06 1.12 1.18 1.24]
#define BLEACH_TINT_STRENGTH 0.35 // [0.00 0.15 0.25 0.35 0.55 0.70]

uniform sampler2D colortex0;

varying vec2 texcoord;

vec3 srgbToLinear(vec3 c) {
    return pow(clamp(c, vec3(0.0), vec3(1.0)), vec3(2.2));
}

vec3 linearToSrgb(vec3 c) {
    return pow(clamp(c, vec3(0.0), vec3(1.0)), vec3(1.0 / 2.2));
}

// Reinhard estendido normalizado pelo ponto branco E:
// - Dominio: u >= 0; denominador 1.0 + u >= 1.0 (sem divisao por zero)
// - Estritamente monotonico crescente por canal
// - Preserva branco unitario: input linear 1.0 -> mapped = 1.0
vec3 toneMapWhitePreserving(vec3 lin, float exposure) {
    float safeExp = max(exposure, 0.01);
    vec3 u = max(lin, vec3(0.0)) * safeExp;
    vec3 num = u * (vec3(1.0) + 0.25 * u);
    vec3 mappedRaw = num / (vec3(1.0) + u);
    float whiteNorm = (safeExp * (1.0 + 0.25 * safeExp)) / (1.0 + safeExp);
    return clamp(mappedRaw / max(whiteNorm, 1e-5), vec3(0.0), vec3(1.0));
}

void main() {
    // Limita entrada normalizada de colortex0 ao intervalo [0, 1] (nao filtra NaN)
    vec3 color = clamp(texture2D(colortex0, texcoord).rgb, vec3(0.0), vec3(1.0));

#ifdef COLOR_EFFECT
    vec3 linearCol = srgbToLinear(color);
    vec3 mapped = toneMapWhitePreserving(linearCol, BLEACH_EXPOSURE);

    float luma = dot(mapped, vec3(0.2126, 0.7152, 0.0722));
    // Saturacao adaptativa (vibrance): realca tons medios sem clipar canais de blocos ja saturados
    float chroma = max(mapped.r, max(mapped.g, mapped.b)) - min(mapped.r, min(mapped.g, mapped.b));
    float effSat = 1.0 + (BLEACH_SATURATION - 1.0) * (1.0 - 0.75 * clamp(chroma, 0.0, 1.0));
    vec3 graded = max(mix(vec3(luma), mapped, effSat), vec3(0.0));

    // Split-toning sutil Bleach: sombras frias limpas + realces marfim quentes
    float shadowWeight = 1.0 - smoothstep(0.0, 0.55, luma);
    float highWeight = smoothstep(0.35, 1.0, luma);
    vec3 splitTint = mix(vec3(1.0), vec3(0.95, 0.98, 1.06), shadowWeight)
                   * mix(vec3(1.0), vec3(1.03, 1.01, 0.96), highWeight);
    graded = clamp(graded * mix(vec3(1.0), splitTint, BLEACH_TINT_STRENGTH), vec3(0.0), vec3(1.0));

    color = linearToSrgb(graded);
#endif

    gl_FragData[0] = vec4(color, 1.0);
}
