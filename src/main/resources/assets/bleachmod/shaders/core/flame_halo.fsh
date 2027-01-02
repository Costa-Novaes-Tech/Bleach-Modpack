#version 150
// The halo of the fire. Light that is only added is lost on a clear sky: this one also covers a part of what is behind it, so it is there by day too.
uniform sampler2D Wide1;
uniform sampler2D Wide2;
uniform sampler2D Wide3;
uniform sampler2D Own;
uniform float Power;
in vec2 place;
out vec4 fragColor;
void main() {
    vec3 c = texture(Wide1, place).rgb * 0.45 + texture(Wide2, place).rgb * 0.55 + texture(Wide3, place).rgb * 0.60;
    float much = max(c.r, max(c.g, c.b)), warm = smoothstep(0.02, 0.20, c.r - c.b); // the ice beside it keeps its own
    float k = (1.0 - exp(-much * 1.9)) * warm * Power * (1.0 - 0.80 * texture(Own, place).a);
    if (k < 0.004) discard;
    vec3 tint = mix(vec3(0.96, 0.27, 0.06), vec3(1.0, 0.80, 0.40), smoothstep(0.22, 0.95, much));
    fragColor = vec4(tint * k, k * 0.72);
}
