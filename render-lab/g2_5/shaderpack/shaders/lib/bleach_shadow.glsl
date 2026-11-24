// Shared Bleach G3-Proto v7 shadow mapping & fast IGN-rotated PCF helpers (GLSL 120)
// Optimized for Intel Iris Xe while preserving crisp Sun & Moon shadows.

const int shadowMapResolution = 1024; // [512 1024 1536]
const float shadowDistance = 64.0; // [48.0 64.0 96.0]
const float shadowDistanceRenderMul = 0.65;
const float entityShadowDistanceMul = 0.50;
const float sunPathRotation = -30.0;

vec2 bleachDistortShadow(vec2 pos) {
    float dist = length(pos);
    float factor = mix(1.0, dist, 0.78);
    return pos / max(factor, 0.0001);
}

#if defined(BLEACH_SHADOW_SAMPLER) && defined(BLEACH_SHADOWS)
#define BLEACH_SHADOW_TAPS 4 // [1 4 9]

uniform sampler2D shadowtex1;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;

float bleachSampleShadow(vec3 vPos, vec3 vNormal, float ndl, float skyLight, float rain) {
    // Early-out: deep interiors or faces turned away from celestial light never need shadow taps
    if (skyLight < 0.05 || ndl <= 0.01) {
        return 0.0;
    }
    vec4 feetPos = gbufferModelViewInverse * vec4(vPos, 1.0);
    float dist = length(feetPos.xyz);
    float distFade = 1.0 - smoothstep(shadowDistance * 0.72, shadowDistance * 0.96, dist);
    if (distFade <= 0.001) {
        return mix(1.0, 0.85, rain * 0.4);
    }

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
    float texel = 1.35 / float(shadowMapResolution);
    float lit = 0.0;

#if BLEACH_SHADOW_TAPS == 1
    lit = step(shadowCoord.z - depthBias, texture2D(shadowtex1, shadowCoord.xy).r);
#elif BLEACH_SHADOW_TAPS == 4
    // 4-tap IGN-rotated Vogel/Poisson disk: smoother than 3x3 box at less than half the texture fetches!
    float ang = 6.283185 * fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float cs = cos(ang);
    float sn = sin(ang);
    mat2 rot = mat2(cs, -sn, sn, cs);
    lit += step(shadowCoord.z - depthBias, texture2D(shadowtex1, shadowCoord.xy + (rot * vec2( 0.85,  0.35)) * texel).r);
    lit += step(shadowCoord.z - depthBias, texture2D(shadowtex1, shadowCoord.xy + (rot * vec2(-0.35,  0.85)) * texel).r);
    lit += step(shadowCoord.z - depthBias, texture2D(shadowtex1, shadowCoord.xy + (rot * vec2(-0.85, -0.35)) * texel).r);
    lit += step(shadowCoord.z - depthBias, texture2D(shadowtex1, shadowCoord.xy + (rot * vec2( 0.35, -0.85)) * texel).r);
    lit *= 0.25;
#else
    for (int ox = -1; ox <= 1; ox++) {
        for (int oy = -1; oy <= 1; oy++) {
            vec2 off = vec2(float(ox), float(oy)) * texel;
            float sDepth = texture2D(shadowtex1, shadowCoord.xy + off).r;
            lit += step(shadowCoord.z - depthBias, sDepth);
        }
    }
    lit /= 9.0;
#endif

    lit = mix(lit, 1.0, rain * 0.65);
    return mix(1.0, lit, distFade);
}
#endif
