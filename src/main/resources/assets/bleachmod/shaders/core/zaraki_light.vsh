#version 150
#moj_import <fog.glsl>
// The light of Zaraki. Everything arrives around the camera, already in its place.
in vec3 Position;
in vec4 Color;  // what shows of it: see zaraki_light.glsl
in vec2 UV0;    // where in the shape this corner is, in the measure of the shape, and 64 more across for each number of the shape
in ivec2 UV1;   // four numbers of the shape / 512
in ivec2 UV2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
out float lightDistance;
out vec2 lightAt;
flat out vec4 lightForm;
flat out vec4 lightShow;
flat out int lightKind;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    lightDistance = fog_distance(ModelViewMat, Position, FogShape);
    lightForm = vec4(vec2(UV1), vec2(UV2)) / 512.0;
    lightKind = int(floor((UV0.x + 32.0) / 64.0));
    lightAt = vec2(UV0.x - float(lightKind) * 64.0, UV0.y);
    lightShow = lightKind == 4 ? Color : vec4(Color.xy, Color.z * 16.0, Color.w); // the number of a piece, or the blue of the dust
}
