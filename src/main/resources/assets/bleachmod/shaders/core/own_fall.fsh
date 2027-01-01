#version 150
// Light that falls on what is around: each dot of the picture finds its place in the world by its depth, and takes light by how far and how turned it is.
uniform sampler2D Scene;
uniform sampler2D Depth;
uniform sampler2D Own; // what shines by itself takes none
uniform int Many;      // how many lamps there are
uniform mat4 Back;     // from the screen to the world, around the camera
uniform vec4 Lamp0; uniform vec4 Tint0;
uniform vec4 Lamp1; uniform vec4 Tint1;
uniform vec4 Lamp2; uniform vec4 Tint2;
uniform vec4 Lamp3; uniform vec4 Tint3;
uniform vec4 Lamp4; uniform vec4 Tint4;
uniform vec4 Lamp5; uniform vec4 Tint5;
uniform vec4 Lamp6; uniform vec4 Tint6;
uniform vec4 Lamp7; uniform vec4 Tint7;
uniform vec4 Lamp8; uniform vec4 Tint8;
uniform vec4 Lamp9; uniform vec4 Tint9;
uniform vec4 Lamp10; uniform vec4 Tint10;
uniform vec4 Lamp11; uniform vec4 Tint11;
in vec2 place;
out vec4 fragColor;
vec3 found(vec2 at) { vec4 p = Back * vec4(vec3(at, texture(Depth, at).r) * 2.0 - 1.0, 1.0); return p.xyz / p.w; }
vec3 light(vec3 at, vec3 face, vec4 lamp, vec4 tint) {
    if (tint.r + tint.g + tint.b <= 0.0) return vec3(0.0); // most of the twelve are off
    vec3 way = lamp.xyz - at; float far = length(way), k = max(0.0, 1.0 - far * far / (lamp.w * lamp.w));
    return tint.rgb * k * k / (1.0 + far * far * 0.10) * (0.35 + 0.65 * max(0.0, dot(face, way / max(far, 0.01))));
}
void main() {
    float depth = texture(Depth, place).r;
    if (depth >= 1.0) discard;
    float own = texture(Own, place).a;
    if (own >= 0.998) discard; // it would take nothing: do not work it out
    vec2 dot1 = 1.0 / vec2(textureSize(Depth, 0));
    vec3 at = found(place), r = found(place + vec2(dot1.x, 0.0)) - at, l = at - found(place - vec2(dot1.x, 0.0)), u = found(place + vec2(0.0, dot1.y)) - at, d = at - found(place - vec2(0.0, dot1.y));
    vec3 face = normalize(cross(dot(r, r) < dot(l, l) ? r : l, dot(u, u) < dot(d, d) ? u : d)); // of two neighbours the closer: at a border the other one is another thing
    if (dot(face, at) > 0.0) face = -face;
    vec3 sum = vec3(0.0);
    if (Many > 0) sum += light(at, face, Lamp0, Tint0);
    if (Many > 1) sum += light(at, face, Lamp1, Tint1);
    if (Many > 2) sum += light(at, face, Lamp2, Tint2);
    if (Many > 3) sum += light(at, face, Lamp3, Tint3);
    if (Many > 4) sum += light(at, face, Lamp4, Tint4);
    if (Many > 5) sum += light(at, face, Lamp5, Tint5);
    if (Many > 6) sum += light(at, face, Lamp6, Tint6);
    if (Many > 7) sum += light(at, face, Lamp7, Tint7);
    if (Many > 8) sum += light(at, face, Lamp8, Tint8);
    if (Many > 9) sum += light(at, face, Lamp9, Tint9);
    if (Many > 10) sum += light(at, face, Lamp10, Tint10);
    if (Many > 11) sum += light(at, face, Lamp11, Tint11);
    vec3 base = texture(Scene, place).rgb;
    // The colour of the thing is not known, only how it looks now: its drawing is kept and lifted, and a little is added where all is dark.
    base = mix(base, vec3(dot(base, vec3(0.299, 0.587, 0.114))), 0.5); // what is dark at night is dark blue: the light brings its own colour
    fragColor = vec4(sum * (base * 2.6 + 0.045) * (1.0 - base) * (1.0 - own), 0.0);
}
