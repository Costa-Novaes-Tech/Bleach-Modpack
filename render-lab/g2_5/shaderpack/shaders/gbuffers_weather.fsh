#version 120

uniform sampler2D texture;
uniform sampler2D lightmap;
uniform int worldTime;
uniform float rainStrength;
uniform float thunderStrength;
uniform vec3 fogColor;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 viewPos;

#include "/lib/bleach_time.glsl"

void main() {
    vec4 tex = texture2D(texture, texcoord) * glcolor;
    // Soft alpha cutoff so rain streaks and snow remain crisp across all chunks
    if (tex.a < 0.03) {
        discard;
    }

    float night = bleachNightFactor(worldTime);
    float sunset = bleachSunsetFactor(worldTime);
    float heat = bleachHeatFactor(fogColor, worldTime);
    float blockLight = clamp((lmcoord.x - 0.03125) / 0.9375, 0.0, 1.0);

    vec3 lm = max(texture2D(lightmap, lmcoord).rgb, vec3(0.28, 0.31, 0.38));
    vec3 skyWeatherTint = mix(vec3(0.86, 0.92, 1.00), vec3(0.98, 0.80, 0.64), sunset * 0.65);
    skyWeatherTint = mix(skyWeatherTint, vec3(0.60, 0.72, 0.92), night);
    if (heat > 0.005) {
        skyWeatherTint = mix(skyWeatherTint, vec3(1.00, 0.54, 0.24), heat * 0.65);
    }

    vec3 color = tex.rgb * lm * skyWeatherTint;
    color += vec3(0.95, 0.70, 0.38) * pow(blockLight, 1.6) * 0.42;
    color *= (1.06 + thunderStrength * 0.18);

    // Let Minecraft's native glcolor.a control radial fade cleanly without clipping nearby chunks
    float alpha = clamp(tex.a * (0.86 + rainStrength * 0.14), 0.0, 0.94);

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = vec4(clamp(color, 0.0, 1.0), alpha);
    gl_FragData[1] = vec4(0.0, 0.0, 0.0, alpha);
}
