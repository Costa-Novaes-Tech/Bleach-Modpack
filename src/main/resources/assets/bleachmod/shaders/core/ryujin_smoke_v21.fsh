#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float SceneSeconds;
uniform float OwnerSeed;
uniform float GustStrength;
uniform float SmokeRate;
uniform float SceneOpacity;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in float phaseSeed;
in float gustWeight;
in float grazingAlpha;

out vec4 fragColor;

vec2 tileUV(int frameIdx, vec2 localUV) {
    int f = frameIdx & 15;
    float col = float(f & 3);
    float row = float(f >> 2);
    // Clamping interno [0.02..0.98] garante zero vazamento entre tiles 128x128 vizinhos
    vec2 safe = clamp(localUV, vec2(0.02), vec2(0.98));
    return (vec2(col, row) + safe) * 0.25;
}

vec4 sampleAtlasInterpolated(sampler2D atlas, vec2 localUV, float frameTime) {
    float wrapped = mod(frameTime, 16.0);
    if (wrapped < 0.0) wrapped += 16.0;
    int f0 = int(floor(wrapped)) & 15;
    int f1 = (f0 + 1) & 15;
    float frac = fract(wrapped);
    vec4 c0 = texture(atlas, tileUV(f0, localUV));
    vec4 c1 = texture(atlas, tileUV(f1, localUV));
    return mix(c0, c1, frac);
}

void main() {
    float t = SceneSeconds;
    float seed = OwnerSeed + phaseSeed * 13.7;
    float gLocal = clamp(GustStrength * (0.35 + 0.65 * gustWeight), 0.0, 1.0);

    // 1. Fluxo laminar ascendente + turbulencia de dominio deterministica
    float driftSpeed = SmokeRate + gLocal * 3.8;
    float frameBase = t * driftSpeed + phaseSeed * 16.0;

    // Warp suave de UV dentro do tile para deslocar e cisalhar a fumaca sem saltar borda
    float wx = sin(texCoord0.y * 6.28318 - t * 2.1 + seed) * (0.045 + 0.055 * gLocal);
    float wy = cos(texCoord0.x * 5.2 + t * 1.6 + seed * 0.7) * 0.032;
    vec2 advectedUV = texCoord0 + vec2(wx, sin(t * 0.88 + phaseSeed * 6.28318) * 0.04 + wy);

    // 2. Amostra interpolada do atlas principal (Massa ou Filete)
    vec4 mainSmoke = sampleAtlasInterpolated(Sampler0, advectedUV, frameBase);

    // 3. Amostra defasada do atlas de redemoinho (Sampler1) para erodir bordas e variar densidade
    vec2 eddyUV = texCoord0 * 0.92 + vec2(0.04) + vec2(wy * 0.8, -wx * 0.8);
    vec4 eddySmoke = sampleAtlasInterpolated(Sampler1, eddyUV, frameBase * 1.19 + 5.3 + phaseSeed * 7.0);

    // Erosao organica de contorno: a borda muda de forma enquanto a massa desliza
    float combinedDensity = mainSmoke.a * (0.62 + 0.56 * eddySmoke.a);
    float erodeLow = 0.07 + 0.11 * gLocal * (1.0 - mainSmoke.a);
    // The atlases average low alpha. Preserve their irregular shape, but give the
    // face and wall connectors enough coverage to read against a night sky.
    float coverage = smoothstep(erodeLow * 0.55, 0.66, combinedDensity);
    vec2 edge = min(texCoord0, vec2(1.0) - texCoord0);
    float softBoundary = smoothstep(0.0, 0.16, edge.x) * smoothstep(0.0, 0.16, edge.y);
    vec2 oval=(texCoord0-.5)*2.0;
    float boundaryRadius=length(oval)+.07*sin(oval.y*8.0+t*.8+seed)*sin(oval.x*7.0-t*.6);
    softBoundary *= 1.0-smoothstep(.68,1.02,boundaryRadius);
    float finalAlpha = min(0.62, pow(coverage, 0.72) * softBoundary * 1.18 * vertexColor.a
            * ColorModulator.a * grazingAlpha * SceneOpacity);

    if (finalAlpha < 0.008) {
        discard;
    }

    // Contraste interno suave de carvao / cinza-escuro (dobras vivas sem chapa lisa)
    vec3 darkShade = mix(mainSmoke.rgb, eddySmoke.rgb * 0.88, 0.34);
    vec3 finalRgb = max(darkShade, vec3(0.14)) * (0.78 + 0.45 * vertexColor.rgb)
            * ColorModulator.rgb;

    vec4 color = vec4(finalRgb, finalAlpha);
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
