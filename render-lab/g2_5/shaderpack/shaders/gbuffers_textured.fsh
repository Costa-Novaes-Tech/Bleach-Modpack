#version 120

uniform sampler2D texture;
uniform sampler2D lightmap;
uniform float alphaTestRef;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;

void main() {
    vec4 color = texture2D(texture, texcoord) * glcolor;
    color.rgb *= texture2D(lightmap, lmcoord).rgb;
    if (color.a < alphaTestRef) {
        discard;
    }

    // Bright particles, flames, Photon embers & Benihime spotlights feed selective bloom cleanly
    float luma = dot(color.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 emissive = color.rgb * smoothstep(0.62, 0.98, luma) * 0.65 * color.a;

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = color;
    gl_FragData[1] = vec4(clamp(emissive, 0.0, 1.0), color.a);
}
