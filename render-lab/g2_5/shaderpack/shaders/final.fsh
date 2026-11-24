#version 120

#define COLOR_EFFECT
#define BLEACH_BLOOM
#define BLEACH_EXPOSURE 1.06 // [1.00 1.03 1.06 1.10 1.14]
#define BLEACH_SATURATION 1.10 // [1.00 1.06 1.10 1.15 1.20]
#define BLEACH_TINT_STRENGTH 0.35 // [0.00 0.20 0.35 0.50 0.65]
#define BLEACH_BLOOM_STRENGTH 0.45 // [0.00 0.25 0.45 0.65 0.85]

uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform float viewHeight;

varying vec2 texcoord;

vec3 srgbToLinear(vec3 c) {
    return pow(clamp(c, vec3(0.0), vec3(1.0)), vec3(2.2));
}

vec3 linearToSrgb(vec3 c) {
    return pow(clamp(c, vec3(0.0), vec3(1.0)), vec3(1.0 / 2.2));
}

vec3 toneMapWhitePreserving(vec3 lin, float exposure) {
    float safeExp = max(exposure, 0.01);
    vec3 u = max(lin, vec3(0.0)) * safeExp;
    vec3 num = u * (vec3(1.0) + 0.25 * u);
    vec3 mappedRaw = num / (vec3(1.0) + u);
    float whiteNorm = (safeExp * (1.0 + 0.25 * safeExp)) / (1.0 + safeExp);
    return clamp(mappedRaw / max(whiteNorm, 1e-5), vec3(0.0), vec3(1.0));
}

void main() {
    vec3 color = clamp(texture2D(colortex0, texcoord).rgb, vec3(0.0), vec3(1.0));

    vec3 bloom = vec3(0.0);
#ifdef BLEACH_BLOOM
    if (BLEACH_BLOOM_STRENGTH > 0.001) {
        float py = 2.0 / max(viewHeight, 1.0);
        bloom += texture2D(colortex1, texcoord + vec2(0.0, -4.0 * py)).rgb * 0.05;
        bloom += texture2D(colortex1, texcoord + vec2(0.0, -3.0 * py)).rgb * 0.09;
        bloom += texture2D(colortex1, texcoord + vec2(0.0, -2.0 * py)).rgb * 0.12;
        bloom += texture2D(colortex1, texcoord + vec2(0.0, -1.0 * py)).rgb * 0.15;
        bloom += texture2D(colortex1, texcoord).rgb * 0.18;
        bloom += texture2D(colortex1, texcoord + vec2(0.0,  1.0 * py)).rgb * 0.15;
        bloom += texture2D(colortex1, texcoord + vec2(0.0,  2.0 * py)).rgb * 0.12;
        bloom += texture2D(colortex1, texcoord + vec2(0.0,  3.0 * py)).rgb * 0.09;
        bloom += texture2D(colortex1, texcoord + vec2(0.0,  4.0 * py)).rgb * 0.05;
    }
#endif

#ifdef COLOR_EFFECT
    vec3 linearCol = srgbToLinear(color);
#ifdef BLEACH_BLOOM
    linearCol += srgbToLinear(bloom) * BLEACH_BLOOM_STRENGTH;
#endif
    vec3 mapped = toneMapWhitePreserving(linearCol, BLEACH_EXPOSURE);

    float luma = dot(mapped, vec3(0.2126, 0.7152, 0.0722));
    float chroma = max(mapped.r, max(mapped.g, mapped.b)) - min(mapped.r, min(mapped.g, mapped.b));
    float effSat = 1.0 + (BLEACH_SATURATION - 1.0) * (1.0 - 0.75 * clamp(chroma, 0.0, 1.0));
    vec3 graded = max(mix(vec3(luma), mapped, effSat), vec3(0.0));

    // Subtle Bleach split-toning: cool shadow shadows + warm ivory highlights
    float shadowWeight = 1.0 - smoothstep(0.0, 0.55, luma);
    float highWeight = smoothstep(0.38, 0.96, luma);
    vec3 splitTint = mix(vec3(1.0), vec3(0.94, 0.97, 1.07), shadowWeight)
                   * mix(vec3(1.0), vec3(1.03, 1.01, 0.96), highWeight);
    graded = clamp(graded * mix(vec3(1.0), splitTint, BLEACH_TINT_STRENGTH), vec3(0.0), vec3(1.0));

    color = linearToSrgb(graded);
#else
    color = clamp(color + bloom * BLEACH_BLOOM_STRENGTH * 0.5, vec3(0.0), vec3(1.0));
#endif

    gl_FragData[0] = vec4(color, 1.0);
}
