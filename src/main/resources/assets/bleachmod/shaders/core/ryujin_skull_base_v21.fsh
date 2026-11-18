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
uniform float SceneSeconds;
uniform float OwnerPhase;
uniform float FlowStrength;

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

    // Move charcoal detail inside the face while preserving the original alpha/depth
    // silhouette. The mask excludes sockets, nose and tooth margins.
    float flowMask = allowFade * FlowStrength * smoothstep(0.68, 0.95, canonical.a);
    float slow = sin(texCoord0.y * 27.0 + texCoord0.x * 17.0 - SceneSeconds * 1.8 + OwnerPhase);
    float shear = cos(texCoord0.x * 31.0 - texCoord0.y * 13.0 + SceneSeconds * 1.2 + OwnerPhase);
    vec2 flowUV = vec2(shear * 0.004, slow * 0.011) * flowMask;
    vec3 movingCharcoal = texture(Sampler0, texCoord0 + flowUV).rgb;
    vec3 rgb = mix(canonical.rgb, movingCharcoal, flowMask) * vertexColor.rgb * ColorModulator.rgb
            * mix(0.70, 1.0, frontViewFactor * profileFade);
    fragColor = linear_fog(vec4(rgb, alpha), vertexDistance, FogStart, FogEnd, FogColor);
}
