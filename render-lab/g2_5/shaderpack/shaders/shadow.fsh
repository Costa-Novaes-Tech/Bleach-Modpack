#version 120

uniform sampler2D texture;

varying vec2 texcoord;
varying vec4 glcolor;

void main() {
    vec4 albedo = texture2D(texture, texcoord) * glcolor;
    if (albedo.a < 0.12) {
        discard;
    }
    /* DRAWBUFFERS:0 */
    gl_FragData[0] = albedo;
}
