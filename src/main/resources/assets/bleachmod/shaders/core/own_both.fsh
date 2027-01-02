#version 150
// The light that falls and then the glow over it, in one pass and with one copy of the picture.
uniform sampler2D Scene;
in vec2 place;
out vec4 fragColor;
#moj_import <bleachmod:own_fall.glsl>
#moj_import <bleachmod:own_glow.glsl>
void main() {
    vec3 was = texture(Scene, place).rgb, lit = floor(min(was + fallen(place, was), 1.0) * 255.0 + 0.5) / 255.0; // as the picture would keep it between two passes
    fragColor = vec4(lit - was + glowing(place, lit), 0.0);
}
