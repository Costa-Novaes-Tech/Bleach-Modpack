#version 120

#define BLEACH_ATMOS_FOG
#define BLEACH_BLOOM
#define BLEACH_GODRAYS

uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D depthtex0;
uniform int worldTime;
uniform float rainStrength;
uniform float near;
uniform float far;
uniform float viewWidth;
uniform vec3 fogColor;
uniform vec3 shadowLightPosition;
uniform mat4 gbufferProjection;

varying vec2 texcoord;

#include "/lib/bleach_time.glsl"

float linearizeDepth(float d) {
    return (2.0 * near * far) / max(far + near - (d * 2.0 - 1.0) * (far - near), 1e-4);
}

void main() {
    vec3 scene = clamp(texture2D(colortex0, texcoord).rgb, vec3(0.0), vec3(1.0));
    float depth = texture2D(depthtex0, texcoord).r;
    float night = bleachNightFactor(worldTime);
    float sunset = bleachSunsetFactor(worldTime);
    float heat = bleachHeatFactor(fogColor, worldTime);

#ifdef BLEACH_ATMOS_FOG
    if (depth < 0.9999) {
        float dist = linearizeDepth(depth);
        float density = 0.0040 + 0.0036 * night + 0.0028 * sunset + 0.0065 * rainStrength + 0.0032 * heat;
        float fogAmt = 1.0 - exp(-max(dist - 14.0, 0.0) * density);
        fogAmt = clamp(fogAmt * (0.56 - 0.08 * heat), 0.0, 0.62);
        vec3 fogCol = bleachFogTint(worldTime, rainStrength);
        if (heat > 0.005) {
            // Subtle distant smoky-ember haze far behind the skull
            fogCol = mix(fogCol, vec3(0.13, 0.042, 0.014), heat * 0.62);
        }
        scene = mix(scene, fogCol, fogAmt);
    }
#endif

#ifdef BLEACH_GODRAYS
    // Lightweight 8-tap radial Sun/Moon crepuscular shafts (Soul Society sunset & Hueco Mundo moonlight)
    vec3 lightDir = normalize(shadowLightPosition);
    float facingLight = smoothstep(0.20, 0.88, -lightDir.z) * (1.0 - rainStrength * 0.85) * (1.0 - heat * 0.85);
    if (facingLight > 0.01) {
        vec4 lightClip = gbufferProjection * vec4(shadowLightPosition, 1.0);
        if (lightClip.w > 0.001) {
            vec2 lightUv = (lightClip.xy / lightClip.w) * 0.5 + 0.5;
            vec2 delta = (lightUv - texcoord) * 0.085;
            vec2 sampleUv = texcoord;
            float rays = 0.0;
            float weight = 1.0;
            for (int i = 0; i < 8; i++) {
                sampleUv += delta;
                if (sampleUv.x >= 0.0 && sampleUv.x <= 1.0 && sampleUv.y >= 0.0 && sampleUv.y <= 1.0) {
                    float skyVis = step(0.9994, texture2D(depthtex0, sampleUv).r);
                    rays += skyVis * weight;
                }
                weight *= 0.84;
            }
            rays /= 5.2;
            float radialFalloff = 1.0 - clamp(length(texcoord - lightUv) * 1.15, 0.0, 1.0);
            vec3 rayCol = mix(vec3(1.00, 0.90, 0.68), vec3(1.00, 0.56, 0.24), sunset);
            rayCol = mix(rayCol, vec3(0.46, 0.62, 0.92), night);
            float rayStrength = mix(0.16, 0.28, sunset);
            rayStrength = mix(rayStrength, 0.14, night);
            scene += rayCol * rays * radialFalloff * facingLight * rayStrength;
        }
    }
#endif

    // Horizontal 9-tap separable Gaussian blur of colortex1 for selective bloom
    vec3 blurH = vec3(0.0);
#ifdef BLEACH_BLOOM
    float px = 2.0 / max(viewWidth, 1.0);
    blurH += texture2D(colortex1, texcoord + vec2(-4.0 * px, 0.0)).rgb * 0.05;
    blurH += texture2D(colortex1, texcoord + vec2(-3.0 * px, 0.0)).rgb * 0.09;
    blurH += texture2D(colortex1, texcoord + vec2(-2.0 * px, 0.0)).rgb * 0.12;
    blurH += texture2D(colortex1, texcoord + vec2(-1.0 * px, 0.0)).rgb * 0.15;
    blurH += texture2D(colortex1, texcoord).rgb * 0.18;
    blurH += texture2D(colortex1, texcoord + vec2( 1.0 * px, 0.0)).rgb * 0.15;
    blurH += texture2D(colortex1, texcoord + vec2( 2.0 * px, 0.0)).rgb * 0.12;
    blurH += texture2D(colortex1, texcoord + vec2( 3.0 * px, 0.0)).rgb * 0.09;
    blurH += texture2D(colortex1, texcoord + vec2( 4.0 * px, 0.0)).rgb * 0.05;
#endif

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = vec4(clamp(scene, 0.0, 1.0), 1.0);
    gl_FragData[1] = vec4(clamp(blurH, 0.0, 1.0), 1.0);
}
