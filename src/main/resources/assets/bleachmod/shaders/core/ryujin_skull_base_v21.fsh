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
in float isOccluder;
in float isRearPart;
in float grazingNdv;

out vec4 fragColor;

float socket(vec2 uv, vec2 center) {
    return 1.0 - smoothstep(0.55, 1.0, length((uv-center)/vec2(0.105,0.075)));
}

void main() {
    if (isOccluder > 0.5) {
        // Depth-only organic smoke occlusion mask coupled to skull cranium and jaw.
        // Dense interior guarantees zero solar leak; edges erode organically with multi-frequency smoke turbulence.
        float w1 = sin(texCoord0.x * 41.0 + texCoord0.y * 27.0 - SceneSeconds * 2.1 + OwnerPhase);
        float w2 = cos(texCoord0.x * 67.0 - texCoord0.y * 43.0 + SceneSeconds * 1.5 + OwnerPhase * 1.7);
        float w3 = sin((texCoord0.x * 89.0 + texCoord0.y * 53.0) - SceneSeconds * 2.7);
        float organic = 0.5 + 0.24 * w1 + 0.16 * w2 + 0.10 * w3;
        float rimThreshold = mix(0.22, 0.72, organic);
        float coverage = vertexColor.a * ColorModulator.a * SceneOpacity;
        if (coverage < rimThreshold) {
            discard;
        }
        fragColor = vec4(0.0);
        return;
    }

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
    // Feather exposed temples, keeping the central mouth/depth mask intact.
    float templeEdge = smoothstep(.10, .25, min(texCoord0.x, 1.0-texCoord0.x));
    alpha *= templeEdge;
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
    float eye = max(socket(texCoord0, vec2(.36,.42)), socket(texCoord0, vec2(.62,.42)));
    float reveal = smoothstep(6.8, 8.3, SceneSeconds);
    float eyeReveal = smoothstep(6.2, 7.3, SceneSeconds);
    float detailReveal = max(reveal, eye * eyeReveal);
    float cloud = .055 + .025 * sin(texCoord0.x*36.0 + slow + SceneSeconds*.7);
    rgb = mix(vec3(cloud), rgb, detailReveal);
    if (isRearPart > .5) {
        // Rear volume has smoke detail only, never a duplicate face.
        rgb = vec3(cloud * .75);
    } else if (eye > .001) {
        vec2 center = texCoord0.x < .5 ? vec2(.36,.42) : vec2(.62,.42);
        vec2 q = (texCoord0-center)/vec2(.105,.075);
        float radius = length(q);
        float bite = smoothstep(9.7, 9.95, SceneSeconds);
        float spin = SceneSeconds*.65 + bite*2.5;
        float angle = atan(q.y,q.x);
        float turbulence = sin(q.x*11.0+SceneSeconds*.9+OwnerPhase)
                         * cos(q.y*9.0-SceneSeconds*.7);
        float curl = .5 + .5*sin(angle*2.0 + radius*13.0 - spin + turbulence*1.8);
        curl *= .45+.55*sin(angle+SceneSeconds*.4+center.x*17.0)*sin(angle+SceneSeconds*.4+center.x*17.0);
        float rim = smoothstep(.25,.65,radius)*(1.0-smoothstep(.75,1.0,radius));
        rgb = mix(rgb, vec3(.008 + rim*curl*.065), eye*eyeReveal);
    }
    fragColor = linear_fog(vec4(rgb, alpha), vertexDistance, FogStart, FogEnd, FogColor);
}
