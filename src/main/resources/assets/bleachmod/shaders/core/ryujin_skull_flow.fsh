#version 150
#moj_import <fog.glsl>
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform float SceneSeconds;
uniform float FlowStrength;
uniform float OwnerPhase;
in float skullDistance;
in vec4 skullColor;
in vec2 skullUV;
in float smokeMask;
out vec4 fragColor;
void main() {
    vec4 canonical = texture(Sampler0, skullUV);
    vec4 tint = skullColor * ColorModulator;
    // Coverage never follows the moving RGB lookup: the sun mask cannot swim.
    float alpha = canonical.a * tint.a;
    if (alpha < 0.1) discard;
    float mask = clamp(smokeMask, 0.0, 1.0) * FlowStrength * smoothstep(0.70, 0.96, canonical.a);
    vec3 color = canonical.rgb;
    if (mask > 0.001) {
        float side = skullUV.x < 0.5 ? -1.0 : 1.0;
        float curl = sin(skullUV.y * 29.0 + skullUV.x * 18.0 + OwnerPhase);
        vec2 direction = normalize(vec2(side * (0.38 + 0.18 * curl), -1.0));
        if (skullUV.y < 0.30) direction = normalize(vec2(0.65 * curl, -0.6));
        if (skullUV.y > 0.76) direction = normalize(vec2(side * 0.75, -0.45));
        // A travelling two-scale bend has no reset seam or crossfade blur.
        float wave = sin(dot(skullUV, vec2(24.0, 37.0)) - SceneSeconds * 1.65 + OwnerPhase);
        float eddy = cos(dot(skullUV, vec2(43.0, -19.0)) - SceneSeconds * 1.1 + OwnerPhase);
        vec2 crosswind = vec2(-direction.y, direction.x);
        vec2 travel = (direction * wave * 0.0065 + crosswind * eddy * 0.0025) * mask;
        color = mix(color, texture(Sampler0, skullUV - travel).rgb, mask);
    }
    fragColor = vec4(color * tint.rgb, alpha) * linear_fog_fade(skullDistance, FogStart, FogEnd);
}
