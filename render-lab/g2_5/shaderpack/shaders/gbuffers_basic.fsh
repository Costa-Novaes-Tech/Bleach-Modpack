#version 120

varying vec4 glcolor;

void main() {
    float luma = dot(glcolor.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 emissive = glcolor.rgb * smoothstep(0.78, 1.0, luma) * 0.45 * glcolor.a;

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = glcolor;
    gl_FragData[1] = vec4(emissive, glcolor.a);
}
