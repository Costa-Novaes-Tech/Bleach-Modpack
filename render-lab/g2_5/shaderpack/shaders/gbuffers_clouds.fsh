#version 120

#define BLEACH_VOLUMETRIC_CLOUDS

uniform sampler2D texture;

varying vec2 texcoord;
varying vec4 glcolor;

void main() {
#ifdef BLEACH_VOLUMETRIC_CLOUDS
    // Replaced by layered procedural FBM volumetric clouds in gbuffers_skybasic.fsh
    discard;
#else
    vec4 col = texture2D(texture, texcoord) * glcolor;
    if (col.a < 0.05) {
        discard;
    }
    /* DRAWBUFFERS:01 */
    gl_FragData[0] = col;
    gl_FragData[1] = vec4(0.0, 0.0, 0.0, col.a);
#endif
}
