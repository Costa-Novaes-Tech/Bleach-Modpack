#version 150
// Light that falls on what is around: see own_fall.glsl.
uniform sampler2D Scene;
in vec2 place;
out vec4 fragColor;
#moj_import <bleachmod:own_fall.glsl>
void main() { fragColor = vec4(fallen(place, texture(Scene, place).rgb), 0.0); }
