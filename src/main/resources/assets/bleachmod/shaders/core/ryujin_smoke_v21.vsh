#version 150

#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 IViewRotMat;
uniform int FogShape;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out float phaseSeed;
out float gustWeight;
out float grazingAlpha;

void main() {
    vec4 viewPos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * viewPos;
    vertexDistance = fog_distance(ModelViewMat, IViewRotMat * Position, FogShape);
    vertexColor = Color;
    texCoord0 = UV0;
    phaseSeed = float(UV1.x) / 255.0;
    gustWeight = float(UV1.y) / 255.0;
    vec3 vn = mat3(ModelViewMat) * Normal;
    float vnLen = length(vn);
    float vpLen = length(viewPos.xyz);
    float ndv = (vnLen > 0.0001 && vpLen > 0.0001) ? abs(dot(vn / vnLen, -viewPos.xyz / vpLen)) : 1.0;
    grazingAlpha = smoothstep(0.03, 0.28, ndv);
}
