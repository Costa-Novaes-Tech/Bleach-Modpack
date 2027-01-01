#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
out float pictureDistance;
out vec4 pictureColor;
out vec2 pictureUV;
void main() {
    vec4 seen = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * seen;
    pictureDistance = length(seen.xyz);
    pictureColor = Color;
    pictureUV = UV0;
}
