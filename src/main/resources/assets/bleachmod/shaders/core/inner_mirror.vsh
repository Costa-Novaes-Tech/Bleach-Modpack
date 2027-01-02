#version 150

#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform float Rise;
uniform float Dissolve;
uniform float Drift;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out vec3 local;

void main() {
    vec3 pos = Position + vec3(0.0, Rise, 0.0);
    local = pos;
    vertexColor = Color;
    if (Drift > 0.0) {
        // Each face of a tree carries its own number in the alpha, and leaves when its turn comes.
        float seed = Color.a;
        float gone = max(0.0, Dissolve * 1.5 - seed * 0.5);
        pos += vec3(sin(seed * 97.0), 0.35 + 0.65 * cos(seed * 61.0), cos(seed * 131.0)) * gone * gone * 3.2 * Drift;
        vertexColor.a = 1.0;
    }
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    vertexDistance = fog_distance(ModelViewMat, pos, FogShape);
    texCoord0 = UV0;
}
