#version 150
#moj_import <fog.glsl>
// Solid Kido. Everything arrives relative to the camera, already in its place.
in vec3 Position;
in vec4 Color; // heat, what is left last, light of the place or strength, flex
in vec2 UV0;   // along and across, in blocks
in ivec2 UV1;  // how much is torn / 1024 in 11 bits and how seen through it is / 15 in 4, tint * 256 + kind * 8 + palette
in ivec2 UV2;  // flow / 512, tremble / 4096 of a block; for earth and stone the colour of the ground instead, in 5, 6 and 5 bits
in vec3 Normal;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 IViewRotMat;
uniform int FogShape;
out float kidoDistance;
out vec4 kidoChannels;
out vec2 kidoUV;
out vec3 kidoNormal;
out vec3 kidoEye;
out float kidoTorn;
out float kidoFlow;
out float kidoVeil;
flat out int kidoKind;
flat out int kidoPalette;
flat out int kidoTint;
flat out vec3 kidoGround;
void main() {
    float flow = float(UV2.x) / 512.0;
    // The outline and the skin share the same wave, or ink would come loose from light.
    float wave = 0.6 * sin(UV0.x * 5.1 + flow * 7.0 + UV0.y * 12.5664) + 0.4 * sin(UV0.x * 11.7 + flow * 12.0 - UV0.y * 25.1327);
    kidoTint = UV1.y / 256;
    int carried = UV2.y & 0xFFFF;
    kidoGround = vec3(float(carried >> 11), float((carried >> 5) & 63) * 0.5, float(carried & 31)) / 31.0;
    vec3 at = Position + Normal * (kidoTint == 6 || kidoTint == 7 ? 0.0 : wave * Color.a * float(UV2.y) / 4096.0);
    gl_Position = ProjMat * ModelViewMat * vec4(at, 1.0);
    kidoDistance = fog_distance(ModelViewMat, at, FogShape);
    kidoChannels = Color;
    kidoUV = UV0;
    kidoNormal = Normal;
    kidoEye = -at;
    kidoTorn = float(UV1.x & 2047) / 1024.0;
    kidoVeil = float((UV1.x >> 11) & 15) / 15.0;
    kidoFlow = flow;
    int what = UV1.y - kidoTint * 256;
    kidoKind = what / 8;
    kidoPalette = what - kidoKind * 8;
}
