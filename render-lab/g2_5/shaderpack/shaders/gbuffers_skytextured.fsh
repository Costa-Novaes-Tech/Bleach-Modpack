#version 120

#define BLEACH_PROCEDURAL_SKY

uniform sampler2D texture;
uniform float rainStrength;

varying vec2 texcoord;
varying vec4 glcolor;

void main() {
#ifdef BLEACH_PROCEDURAL_SKY
    // Replaced by crisp round procedural Sun & illustrated Full Moon in gbuffers_skybasic.fsh
    discard;
#else
    vec4 color = texture2D(texture, texcoord) * glcolor;
    float luma = dot(color.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 emissive = color.rgb * smoothstep(0.45, 0.95, luma) * (1.0 - rainStrength * 0.65) * 0.75 * color.a;

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = color;
    gl_FragData[1] = vec4(emissive, color.a);
#endif
}
