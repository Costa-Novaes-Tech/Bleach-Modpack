#version 150
#moj_import <fog.glsl>
// The flame of Ryujin Jakka. Everything arrives around the camera, already in its place.
in vec3 Position;
in vec4 Color; // how much this side goes ahead / 1.5, how full of yellow it is, heat of its own, how open it is from behind / 2
in vec2 UV0;   // along the fire, already run, and across it, in blocks
in ivec2 UV1;  // torn / 1024, kind * 256 + seed
in ivec2 UV2;  // from its middle to its border and how long its tongues may be there, in blocks / 1024
in vec3 Normal;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
out float flameDistance;
out vec4 flameLook;
out vec2 flameAt;
out vec2 flameBorder;
out float flameTorn;
out float flameFace; // 1 seen from the front, 0 from its side
flat out int flameKind;
flat out float flameSeed;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    flameDistance = fog_distance(ModelViewMat, Position, FogShape);
    flameLook = Color; flameFace = abs(dot(normalize(Normal + vec3(0.0, 1e-5, 0.0)), normalize(Position + vec3(0.0, 0.0, 1e-5))));
    flameAt = UV0;
    flameBorder = vec2(UV2) / 1024.0;
    flameTorn = float(UV1.x) / 1024.0;
    flameKind = UV1.y / 256;
    flameSeed = float(UV1.y - flameKind * 256);
}
