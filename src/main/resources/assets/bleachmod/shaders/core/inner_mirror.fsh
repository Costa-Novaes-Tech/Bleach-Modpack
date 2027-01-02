#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float Dissolve;
uniform float Glow;
uniform float Cut;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec3 local;

out vec4 fragColor;

float noise(vec3 cell) {
    return fract(sin(dot(cell, vec3(12.9898, 78.233, 37.719))) * 43758.5453);
}

void main() {
    // Nothing is drawn below the water it rises from.
    if (Cut > 0.5 && local.y < 0.0) discard;
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < 0.004) discard;
    if (Glow > 0.5) {
        fragColor = vec4(color.rgb, color.a * linear_fog_fade(vertexDistance, FogStart, FogEnd));
        return;
    }
    if (color.a < 0.1) discard;
    if (Dissolve > 0.0) {
        // It comes apart in small squares, from the water upwards.
        float turn = 0.7 * noise(floor(local * 5.0 + 0.01)) + 0.3 * clamp(local.y / 18.0, 0.0, 1.0);
        if (turn < Dissolve) discard;
        color.rgb = mix(vec3(1.0, 0.86, 0.94), color.rgb, clamp((turn - Dissolve) * 7.0, 0.35, 1.0));
    }
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
