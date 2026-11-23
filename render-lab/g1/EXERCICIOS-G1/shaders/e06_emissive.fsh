#version 150 core

in vec3 vColor;
in vec2 vUV;

uniform sampler2D uAlbedoTex;
uniform sampler2D uEmissiveMaskTex;
uniform vec3 uLightDir;
uniform vec3 uSurfaceNormal;
uniform float uAmbient;
uniform float uEmissiveBoost;
uniform vec3 uReiatsuColor;

out vec4 fragColor;

void main() {
    vec3 albedoLinear = pow(max(texture(uAlbedoTex, vUV).rgb, vec3(0.0)), vec3(2.2));
    float emissiveMask = texture(uEmissiveMaskTex, vUV).r;

    // Iluminacao difusa Lambertiana baixa (cena noturna / penumbra)
    float nDotL = max(0.0, dot(normalize(uSurfaceNormal), normalize(uLightDir)));
    float diffuseLight = uAmbient + (1.0 - uAmbient) * nDotL;

    // Esquerda: Tudo sujeito a luz direcional baixa (sem emissividade separada)
    // Direita: Emissividade contorna a atenuacao direcional e adiciona brilho espiritual,
    //          mas NAO ilumina os blocos vizinhos (nao e luz dinamica do mundo)
    vec3 litSurface = albedoLinear * diffuseLight;
    vec3 finalLinear;
    if (vUV.x < 0.5) {
        finalLinear = litSurface;
    } else {
        vec3 emissiveTerm = uReiatsuColor * emissiveMask * uEmissiveBoost;
        finalLinear = mix(litSurface, emissiveTerm, step(0.1, emissiveMask)) + emissiveTerm * 0.35;
    }

    vec3 outSrgb = pow(max(finalLinear / (1.0 + finalLinear), vec3(0.0)), vec3(1.0 / 2.2));
    float divider = 1.0 - smoothstep(0.0, 0.003, abs(vUV.x - 0.5));
    fragColor = vec4(mix(outSrgb, vec3(1.0), divider), 1.0);
}
