#version 120

uniform float alphaTestRef;

varying vec4 glcolor;

void main() {
    vec4 color = glcolor;
    if (color.a < alphaTestRef) {
        discard;
    }

    /* DRAWBUFFERS:0 */
    gl_FragData[0] = color;
}
