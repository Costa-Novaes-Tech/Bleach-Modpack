#version 150
// The glow alone: see own_glow.glsl.
uniform sampler2D Scene;
in vec2 place;
out vec4 fragColor;
#moj_import <bleachmod:own_glow.glsl>
void main() { fragColor = vec4(glowing(place, texture(Scene, place).rgb), 0.0); }
