// Shared Bleach G3-Proto shadow mapping & 9-tap PCF helpers (GLSL 120)
// Compatible with Oculus 1.8.0 (Iris 1.7.x) across Intel Iris Xe, NVIDIA and AMD.

const int shadowMapResolution = 1024;
const float shadowDistance = 96.0;
const float sunPathRotation = -30.0;

vec2 bleachDistortShadow(vec2 pos) {
    float dist = length(pos);
    float factor = mix(1.0, dist, 0.78);
    return pos / max(factor, 0.0001);
}

#ifdef BLEACH_SHADOW_SAMPLER
uniform sampler2D shadowtex1;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;

float bleachSampleShadow(vec3 vPos, vec3 vNormal, float ndl, float skyLight, float rain) {
    // Skip shadow lookup completely in deep interiors (no sky light) or facing away from light
    if (skyLight < 0.05) {
        return 0.0;
    }
    vec4 feetPos = gbufferModelViewInverse * vec4(vPos, 1.0);
    float dist = length(feetPos.xyz);
    float distFade = 1.0 - smoothstep(shadowDistance * 0.75, shadowDistance * 0.96, dist);
    if (distFade <= 0.001) {
        return mix(1.0, 0.85, rain * 0.4);
    }

    // Slope-scaled normal offset in world space eliminates shadow acne on blocks & arches
    vec3 worldNormal = normalize((gbufferModelViewInverse * vec4(vNormal, 0.0)).xyz);
    float slope = 1.0 - clamp(ndl, 0.0, 1.0);
    float normalBias = 0.04 + 0.08 * slope + 0.0015 * dist;
    feetPos.xyz += worldNormal * normalBias;

    vec4 shadowClip = shadowProjection * (shadowModelView * feetPos);
    shadowClip.xy = bleachDistortShadow(shadowClip.xy);
    shadowClip.z *= 0.2;
    vec3 shadowCoord = shadowClip.xyz * 0.5 + 0.5;

    if (shadowCoord.x < 0.002 || shadowCoord.x > 0.998 ||
        shadowCoord.y < 0.002 || shadowCoord.y > 0.998 ||
        shadowCoord.z < 0.000 || shadowCoord.z > 0.999) {
        return 1.0;
    }

    float depthBias = 0.00045 + 0.00085 * slope;
    float texel = 1.25 / float(shadowMapResolution);
    float lit = 0.0;

    // 9-tap 3x3 soft PCF kernel (fast and stable on Intel Iris Xe)
    for (int ox = -1; ox <= 1; ox++) {
        for (int oy = -1; oy <= 1; oy++) {
            vec2 off = vec2(float(ox), float(oy)) * texel;
            float sDepth = texture2D(shadowtex1, shadowCoord.xy + off).r;
            lit += step(shadowCoord.z - depthBias, sDepth);
        }
    }
    lit /= 9.0;

    // Soften shadows during rain and gently fade near shadowDistance edge
    lit = mix(lit, 1.0, rain * 0.65);
    return mix(1.0, lit, distFade);
}
#endif
