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
uniform vec3 cameraPosition;
uniform vec3 fogColor;
uniform vec3 shadowLightPosition;
uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;

varying vec2 texcoord;

#include "/lib/bleach_time.glsl"

void main() {
    vec3 scene = clamp(texture2D(colortex0, texcoord).rgb, vec3(0.0), vec3(1.0));
    float depth = texture2D(depthtex0, texcoord).r;
    float night = bleachNightFactor(worldTime);
    float sunset = bleachSunsetFactor(worldTime);
    float heat = bleachHeatFactor(fogColor, worldTime);

    vec3 lightDir = normalize(shadowLightPosition);

#ifdef BLEACH_ATMOS_FOG
    vec4 clipPos = vec4(texcoord * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec4 viewPos4 = gbufferProjectionInverse * clipPos;
    vec3 viewPos = viewPos4.xyz / max(abs(viewPos4.w), 1e-4);
    float dist = length(viewPos);
    vec3 viewDir = viewPos / max(dist, 1e-4);
    vec3 worldDir = normalize((gbufferModelViewInverse * vec4(viewDir, 0.0)).xyz);

    // Sun/Moon Mie forward-scattering light streaming realistically through atmospheric mist!
    float sunAlign = clamp(dot(viewDir, lightDir), 0.0, 1.0);
    float mie = (pow(sunAlign, 3.0) * 0.44 + pow(sunAlign, 9.0) * 0.56) * (1.0 - rainStrength * 0.76) * (1.0 - heat * 0.80);
    vec3 scatterCol = mix(vec3(0.98, 0.92, 0.78), vec3(1.00, 0.58, 0.28), sunset);
    scatterCol = mix(scatterCol, vec3(0.38, 0.54, 0.86), night);
    scatterCol = mix(scatterCol, vec3(0.24, 0.29, 0.38), rainStrength * 0.75);
    float mistTintWeight = mie * mix(0.46, 0.76, sunset) * (1.0 - night * 0.42);

    if (depth < 0.9999) {
        // Unified height-dependent valley & distance mist on foreground chunks -> seamless handoff into LOD v6!
        float worldY = cameraPosition.y + worldDir.y * dist;
        float valleyFactor = 1.0 - smoothstep(62.0, 96.0, worldY);
        float baseDensity = 0.0044 + 0.0024 * night + 0.0022 * sunset + 0.0062 * rainStrength + 0.0028 * heat;
        float density = baseDensity * (1.0 + valleyFactor * 0.46);
        float fogAmt = 1.0 - exp(-max(dist - 24.0, 0.0) * density);
        fogAmt = clamp(fogAmt * (0.68 - 0.08 * heat), 0.0, 0.72);
        vec3 baseFog = bleachFogTint(worldTime, rainStrength);
        vec3 fogCol = mix(baseFog, scatterCol, mistTintWeight);
        if (heat > 0.005) {
            fogCol = mix(fogCol, vec3(0.13, 0.042, 0.014), heat * 0.62);
        }
        scene = mix(scene, fogCol, fogAmt);
    } else {
        // Subtle sun-lit volumetric horizon mist veil streaming across distant LOD ridges & sky horizon!
        float horizonBand = smoothstep(-0.30, -0.02, worldDir.y) * (1.0 - smoothstep(0.02, 0.24, worldDir.y));
        float veilStr = horizonBand * (0.06 + mie * mix(0.18, 0.30, sunset)) * (1.0 - night * 0.55) * (1.0 - heat * 0.80);
        vec3 veilCol = mix(bleachFogTint(worldTime, rainStrength), scatterCol, 0.55 + 0.35 * sunset);
        scene = mix(scene, veilCol, clamp(veilStr, 0.0, 0.34));
    }
#endif

#ifdef BLEACH_GODRAYS
    // Fast 5-tap IGN-jittered radial Sun/Moon shafts streaming through clouds & misty horizon
    float facingLight = smoothstep(0.12, 0.84, -lightDir.z) * (1.0 - rainStrength * 0.85) * (1.0 - heat * 0.85);
    if (facingLight > 0.02) {
        vec4 lightClip = gbufferProjection * vec4(shadowLightPosition, 1.0);
        if (lightClip.w > 0.001) {
            vec2 lightUv = (lightClip.xy / lightClip.w) * 0.5 + 0.5;
            float radialFalloff = 1.0 - clamp(length(texcoord - lightUv) * 1.12, 0.0, 1.0);
            if (radialFalloff > 0.01) {
                float ign = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
                vec2 delta = (lightUv - texcoord) * 0.13;
                vec2 sampleUv = texcoord + delta * ign;
                float rays = 0.0;
                float weight = 1.0;
                for (int i = 0; i < 5; i++) {
                    if (sampleUv.x >= 0.0 && sampleUv.x <= 1.0 && sampleUv.y >= 0.0 && sampleUv.y <= 1.0) {
                        rays += step(0.9994, texture2D(depthtex0, sampleUv).r) * weight;
                    }
                    sampleUv += delta;
                    weight *= 0.80;
                }
                rays /= 3.36;
                vec3 rayCol = mix(vec3(1.00, 0.91, 0.70), vec3(1.00, 0.58, 0.26), sunset);
                rayCol = mix(rayCol, vec3(0.46, 0.62, 0.92), night);
                float rayStrength = mix(0.18, 0.32, sunset);
                rayStrength = mix(rayStrength, 0.14, night);
                scene += rayCol * rays * radialFalloff * facingLight * rayStrength;
            }
        }
    }
#endif

    // Fast 5-tap hardware-bilinear Gaussian blur (matches 9-tap radius at 45% fewer texture fetches!)
    vec3 blurH = vec3(0.0);
#ifdef BLEACH_BLOOM
    float px = 2.0 / max(viewWidth, 1.0);
    blurH += texture2D(colortex1, texcoord).rgb * 0.227027;
    blurH += texture2D(colortex1, texcoord + vec2( 1.384615 * px, 0.0)).rgb * 0.316216;
    blurH += texture2D(colortex1, texcoord + vec2(-1.384615 * px, 0.0)).rgb * 0.316216;
    blurH += texture2D(colortex1, texcoord + vec2( 3.230769 * px, 0.0)).rgb * 0.070270;
    blurH += texture2D(colortex1, texcoord + vec2(-3.230769 * px, 0.0)).rgb * 0.070270;
#endif

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = vec4(clamp(scene, 0.0, 1.0), 1.0);
    gl_FragData[1] = vec4(clamp(blurH, 0.0, 1.0), 1.0);
}
