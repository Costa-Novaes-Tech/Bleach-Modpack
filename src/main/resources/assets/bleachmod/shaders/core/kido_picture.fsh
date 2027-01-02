#version 150
#moj_import <fog.glsl>
// A painted picture with its own light. The alpha of each dot says when it goes: it is there while it holds more than the alpha of the corner asks for.
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in float pictureDistance;
in vec4 pictureColor;
in vec2 pictureUV;
out vec4 fragColor;
void main() {
    vec4 paint = texture(Sampler0, pictureUV);
    if (paint.a < max(0.1, pictureColor.a)) discard;
    fragColor = linear_fog(vec4(paint.rgb * pictureColor.rgb * ColorModulator.rgb, 1.0), pictureDistance, FogStart, FogEnd, FogColor);
}
