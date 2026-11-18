#version 120

uniform sampler2D texture;
uniform sampler2D lightmap;
uniform float alphaTestRef;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;

void main() {
    vec4 color = texture2D(texture, texcoord) * glcolor;
    color *= texture2D(lightmap, lmcoord);
    if (color.a < alphaTestRef) {
        discard;
    }

    /* DRAWBUFFERS:0 */
    gl_FragData[0] = color;
}
