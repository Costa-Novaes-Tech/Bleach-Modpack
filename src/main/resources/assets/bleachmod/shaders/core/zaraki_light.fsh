#version 150
#moj_import <bleachmod:zaraki_light.glsl>
uniform float FogStart;
uniform float FogEnd;
uniform float Time;
uniform float Light; // 1: not the picture, only how much of it is light, for the glow
uniform float Calm;  // 1: without flashes, white gives way to lemon
in float lightDistance;
in vec2 lightAt;
flat in vec4 lightForm;
flat in vec4 lightShow;
flat in int lightKind;
out vec4 fragColor;
void main() {
    vec4 c = zarakiLight(lightKind, lightAt, lightForm, lightShow, Time) * (1.0 - clamp((lightDistance - FogStart) / max(FogEnd - FogStart, 0.01), 0.0, 1.0));
    if (c.a < 0.004) discard;
    bool dust = lightKind == 4, steel = lightKind == 3 && lightForm.y < 0.5;
    if (!dust) c.rgb *= mix(vec3(1.0), steel ? vec3(0.84, 0.93, 1.00) : vec3(0.93, 0.90, 0.50), Calm);
    fragColor = Light > 0.5 ? vec4(dust ? vec3(0.0) : c.rgb * (steel ? vec3(0.34, 0.42, 0.52) : vec3(0.42, 0.40, 0.14)) * (1.0 - 0.75 * Calm), c.a) : c;
}
