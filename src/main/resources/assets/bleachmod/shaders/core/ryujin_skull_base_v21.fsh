#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float BaseOuterScale;
uniform float RearShellAlpha;
uniform float FrontViewDot;
uniform float SceneOpacity;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in float isRearPart;
in float grazingNdv;

out vec4 fragColor;

void main() {
    vec4 canonical = texture(Sampler0, texCoord0);
    vec4 regionMask = texture(Sampler1, texCoord0);
    // regionMask.r = zonas permitidas para esmaecimento (testa/laterais);
    // regioes protegidas (orbitas, nariz, dentes) tem r=0 => mantem 1.0 em frente/3-4!
    float allowFade = regionMask.r;
    float frontViewFactor = smoothstep(0.18, 0.60, FrontViewDot);
    float profileFade = smoothstep(0.08, 0.44, grazingNdv);
    float densityScale = mix(1.0, BaseOuterScale, allowFade);
    // Em perfil estrito (~90 deg, FrontViewDot ~ 0), dissolve a casca rigida da face na fumaca (0.02)
    // mantendo Frente (FrontViewDot=1.00 => 1.0) e 3/4 (FrontViewDot=0.82 => 1.0) 100% preservados.
    densityScale *= mix(0.02, 1.0, frontViewFactor) * mix(0.30 + 0.70 * profileFade, profileFade, allowFade);
    if (isRearPart > 0.5) {
        densityScale = RearShellAlpha * smoothstep(0.08, 0.52, grazingNdv);
    }

    float alpha = canonical.a * vertexColor.a * ColorModulator.a * densityScale * SceneOpacity;
    if (alpha < 0.04) {
        discard;
    }

    vec3 rgb = canonical.rgb * vertexColor.rgb * ColorModulator.rgb * mix(0.70, 1.0, frontViewFactor * profileFade);
    fragColor = linear_fog(vec4(rgb, alpha), vertexDistance, FogStart, FogEnd, FogColor);
}
