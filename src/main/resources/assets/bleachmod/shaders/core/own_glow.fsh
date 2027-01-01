#version 150
// The four widths, added: weaker over what is already clear, so that what shines keeps its drawing.
uniform sampler2D Scene;
uniform sampler2D Wide0;
uniform sampler2D Wide1;
uniform sampler2D Wide2;
uniform sampler2D Wide3;
in vec2 place;
out vec4 fragColor;
void main() {
    vec3 base = texture(Scene, place).rgb;
    float keep = 1.0 - 0.80 * clamp(max(base.r, max(base.g, base.b)) * 1.15, 0.0, 1.0);
    vec3 left = (1.0 - texture(Wide0, place).rgb * 0.34 * keep) * (1.0 - texture(Wide1, place).rgb * 0.36 * keep) * (1.0 - texture(Wide2, place).rgb * 0.40 * keep) * (1.0 - texture(Wide3, place).rgb * 0.34 * keep);
    fragColor = vec4((1.0 - base) * (1.0 - left), 0.0);
}
