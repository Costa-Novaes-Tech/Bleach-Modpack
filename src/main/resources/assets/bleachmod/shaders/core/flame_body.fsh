#version 150
#moj_import <fog.glsl>
// The fire of the anime of today (ep. 367, 371 and 372): a heart that burns out into light, then yellow, strong orange and a deep red that is almost black where it ends. The colours run into each other; there is no ink. Its shapes are still drawn by the veins.
// One number goes from dense (red, lit veins) to full (orange and yellow, red veins). It ends along its own veins, in thin tongues, and only the last of its border is thin enough to be seen through.
uniform sampler2D Sampler0; // nearest vein, the same twice finer, slow noise, dry strokes
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float Time;  // ticks
uniform float Light; // 1: only the light it gives
in float flameDistance;
in vec4 flameLook;
in vec2 flameAt;
in vec2 flameBorder;
in float flameTorn;
in float flameFace;
flat in int flameKind;  // 0 a band, with a border on both sides; 1 a shell, whose border is given, and how deep its teeth bite into it; 2 a burning leaf; 3 light alone, without drawing; 4 living fire, for what is right before the eyes: its own noise eats it from the border and from its point, in tongues that come loose, and its border is thinner; 5 a curtain: a band with upright veins; 6 the wall: small tongues and upright threads over one closed sheet; 7 the wave of the Leque: a field of yellow with red lenses and pale sickles, lit along its end; 8 the lance of the Rajada: one body, almost white, with orange only in its folds
flat in float flameSeed;
out vec4 fragColor;

const vec3 DEEP = vec3(0.150, 0.018, 0.010), BLOOD = vec3(0.500, 0.060, 0.016), RED = vec3(0.860, 0.215, 0.028), ORANGE = vec3(0.985, 0.490, 0.055), YELLOW = vec3(1.0, 0.840, 0.215), CORE = vec3(1.0, 0.985, 0.770);
vec3 burning(float h) {
    vec3 c = mix(DEEP, BLOOD, smoothstep(0.00, 0.12, h)); c = mix(c, RED, smoothstep(0.10, 0.25, h)); c = mix(c, ORANGE, smoothstep(0.26, 0.45, h));
    c = mix(c, YELLOW, smoothstep(0.46, 0.67, h)); return mix(c, CORE, smoothstep(0.70, 0.90, h));
}
// What leaks from it as light: its heart most of all, and the red of its border a little.
vec4 shining(vec3 c, float h, float there) { return vec4(c * (0.10 + 0.34 * smoothstep(0.20, 0.55, h) + 0.62 * smoothstep(0.55, 0.92, h)) * there, there) * ColorModulator; } // where it is thin the burnt air still reaches what is behind it
// Its colour over what is behind it; there: how much of it there is.
vec4 over(vec3 c, float there) { return vec4(linear_fog(vec4(c, 1.0) * ColorModulator, flameDistance, FogStart, FogEnd, FogColor).rgb * there, there); }

float chance(float k) { float q = sin(k * 12.9898 + flameSeed * 78.233) * 43758.5453; return q - floor(q); }
// Tongues of the border: they rise slowly and come down at once, so the point leans to where the fire goes. Round where they begin.
float tongue(float u, float period) {
    float k = floor(u / period), f = u / period - k, h = chance(k);
    return h * sqrt(h) * (f < 0.78 ? smoothstep(0.0, 1.0, f / 0.78) : sqrt(max(0.0, (1.0 - f) / 0.22)));
}
// Small tongues, one over the other in their own columns: round at the foot, thin at the point, each with its own time.
float licks(vec2 q, float speed) {
    float k = floor(q.x), u = abs(q.x - k - 0.5), v = fract(q.y - Time * speed * (0.8 + 0.5 * chance(k + 31.0)) + chance(k)), wide = 0.50 * smoothstep(0.0, 0.16, v) * pow(1.0 - v, 0.75);
    return smoothstep(0.0, 0.20, wide - u) * (1.0 - 0.45 * v);
}
// Pale sickles that turn with the wave (ep. 367, 35.4 to 36.7 s): one in most cells, each with its own turn, size and time.
float sickle(vec2 q, float speed, float lean) {
    vec2 k = floor(q); float id = k.x * 7.0 + k.y * 57.0, r = 0.27 + 0.17 * chance(id), life = fract(Time * speed * (0.7 + 0.6 * chance(id + 3.0)) + chance(id + 9.0)), turn = lean + (chance(id + 5.0) - 0.5) * 1.9;
    vec2 p = q - k - 0.5 - 0.16 * (vec2(chance(id + 11.0), chance(id + 17.0)) - 0.5); p = vec2(cos(turn) * p.x + sin(turn) * p.y, (cos(turn) * p.y - sin(turn) * p.x) * 0.80);
    float moon = min(r - length(p), length(p + vec2(r * (0.42 + 0.26 * chance(id + 23.0)), 0.0)) - r * 0.97); // one round taken out of another
    return smoothstep(0.0, max(0.05, fwidth(q.x) * 1.5), moon) * smoothstep(0.0, 0.22, life) * (1.0 - smoothstep(0.62, 1.0, life)) * step(0.22, chance(id + 29.0));
}
void main() {
    float full = flameLook.g, lead = flameLook.r * 1.5, hot = flameLook.b, inner = flameLook.a * 2.0;
    float fade = linear_fog_fade(flameDistance, FogStart, FogEnd);
    if (flameKind == 3) { // a soft body of light behind the drawing
        float k = (1.0 - abs(flameAt.y)) * hot; k = k * k * fade; if (k < 0.01) discard;
        fragColor = vec4(mix(mix(RED, ORANGE, k), CORE, k * k), 1.0) * k; return;
    }
    if (flameKind == 2) { // a leaf, or an ember: a point of light with a red border
        float off = flameBorder.x * (1.0 - flameAt.x * flameAt.x) - abs(flameAt.y), there = smoothstep(0.0, 0.45, off); if (there < 0.12) discard;
        float h = hot * (0.45 + 0.60 * smoothstep(0.0, 0.8, off)); vec3 leaf = burning(h); fragColor = Light > 0.5 ? vec4(leaf * (0.25 + 0.75 * h) * there, there) : over(leaf, there); return;
    }
    if (flameKind == 4) {
        float x = flameAt.y / max(0.001, flameBorder.x + flameBorder.y); vec2 p = vec2(flameAt.x / 16.0, flameAt.y / 5.0) + vec2(flameSeed * 0.37, flameSeed * 0.61);
        vec4 wind = texture(Sampler0, p * vec2(0.9, 0.35) + vec2(-Time * 0.0045, 0.0)); float far = 1.0 - full; // at its point
        x += (wind.b - 0.5) * (0.35 + 1.0 * far); p.y += (wind.b - 0.5) * 0.10;
        vec4 lick = texture(Sampler0, p), small = texture(Sampler0, p * vec2(1.35, 2.6) + vec2(-Time * 0.011, 0.37));
        float eaten = 0.46 * lick.a + 0.30 * (1.0 - min(1.0, lick.r * 2.2)) + 0.38 * small.a, body = 1.0 - x * x;
        float fire = body * mix(0.66, 1.18, full) - eaten * mix(1.02, 0.62, full) * (0.46 + 1.45 * x * x) - flameTorn * 0.9 - hot; // the border is eaten first
        float there = smoothstep(0.0, max(0.085, fwidth(fire) * 1.5), fire); if (there < 0.16) discard;
        float h = 0.10 + fire * 1.25 + 0.26 * (small.b - 0.5) + 0.15 * (0.5 - lick.a) + lead * 0.14 * body - 0.10 * far; h = clamp(h, 0.02, 1.0);
        h = mix(h * 0.62, h, smoothstep(0.02, 0.22, fire)); vec3 c = burning(h);
        fragColor = Light > 0.5 ? shining(c, h, there) : over(c, there); return;
    }
    if (flameKind == 6) { // flameAt: up, already run, and along it, in blocks; flameBorder: how far its end is, and 1 for the open layer before the closed one
        bool before = flameBorder.y > 0.5; vec2 p = vec2(flameAt.x / 16.0, flameAt.y / 5.0) + vec2(flameSeed * 0.37, flameSeed * 0.61);
        vec4 wind = texture(Sampler0, p * vec2(0.42, 0.24) + vec2(-Time * 0.0030, 0.0)); float bend = wind.b - 0.5; p.y += bend * 0.07;
        vec4 lick = texture(Sampler0, p * vec2(0.30, 0.95)), mid = texture(Sampler0, p * vec2(0.62, 2.50) + vec2(-Time * 0.010, 0.37));
        float body = clamp(flameBorder.x / 3.4, 0.0, 1.0), eaten = 0.46 * lick.a + 0.30 * (1.0 - min(1.0, lick.r * 2.2)) + 0.36 * mid.a;
        float fire = body * (before ? 0.86 : 1.22) - eaten * mix(1.05, before ? 1.02 : 0.52, body) - flameTorn * (0.75 + 1.1 * eaten) - hot;
        float foot = flameLook.a, ground = (1.0 - foot) * 1.7; if (foot > 0.0) fire = min(fire, (ground - 0.34 * tongue(flameAt.y, 0.83) - 0.16 * tongue(flameAt.y + 0.4, 0.31)) * 3.0 + 0.25); // its foot is not a line
        float there = smoothstep(0.0, max(0.090, fwidth(fire) * 1.5), fire); if (there < 0.16) discard;
        float away = (1.0 - smoothstep(18.0, 46.0, flameDistance)), up = flameAt.x * 0.52 + bend * 0.8, across = flameAt.y + bend * 0.7;
        float small = licks(vec2(across * 1.55, up), 0.016) * 0.6 + licks(vec2(across * 2.9 + 7.3, up * 1.9), 0.026) * 0.5 * away;
        float thread = (1.0 - smoothstep(0.015, 0.150, lick.r)) * 0.55 + (1.0 - smoothstep(0.010, 0.110, mid.r)) * 0.45 * (0.4 + 0.6 * away);
        float heart = exp(-flameAt.y * flameAt.y / 34.0) * (0.35 + 0.65 * full), sides = smoothstep(5.0, 15.0, abs(flameAt.y)); // behind him it burns out into light; to its ends and its top it is orange
        float h = (before ? 0.70 : 0.60) + 0.62 * bend + 0.24 * (mid.b - 0.5) + 0.27 * small - 0.36 * thread * (1.0 - 0.55 * heart) + 0.24 * heart - 0.10 * sides - 0.20 * (1.0 - full) * (1.0 - full) + 0.30 * foot * foot * (0.35 + small);
        h = clamp(h * mix(0.46, 1.0, smoothstep(0.02, 0.42, fire)), 0.05, 1.0); vec3 c = burning(h);
        fragColor = Light > 0.5 ? shining(c, h, there) * vec4(vec3(0.58), 1.0) : over(c, there); return; // it is wide: as bright as the rest it would drown all
    }
    if (flameKind == 7) { // flameAt: round the roll, already run, and along it, in blocks; lead: how much it hurts there; full: how thin it is to the eyes of its owner; inner: how open it is there
        float hurts = min(1.0, flameLook.r), open = flameLook.a; vec2 p = flameAt + vec2(flameSeed * 3.7, flameSeed * 6.1);
        vec4 wind = texture(Sampler0, p * vec2(0.017, 0.019) + vec2(-Time * 0.0016, Time * 0.0009)); vec2 q = p + (wind.ba - 0.5) * vec2(1.5, 1.0);
        vec4 wide = texture(Sampler0, q * vec2(0.052, 0.105)), fine = texture(Sampler0, q * vec2(0.115, 0.190) + vec2(0.31, 0.57 + Time * 0.0012));
        float lobes = 0.62 * wind.b + 0.38 * wide.a, left = min(flameBorder.x - 0.55 * flameBorder.y * lobes, 9.0); // it ends in lobes, and is never cut straight
        if (open > 0.01) left = min(left, (0.94 - open * 0.62 - lobes) * 2.6);
        if (flameTorn > 0.01) left = min(left, (1.02 - flameTorn * 1.06 - lobes) * 2.6); // and it goes in lobes too, not vein by vein
        float there = smoothstep(0.0, max(0.05, fwidth(left) * 1.5), left); if (there < 0.16) discard;
        float close = (1.0 - smoothstep(12.0, 34.0, flameDistance)), field = 0.60 * (wide.b - 0.5) + 0.34 * (fine.a - 0.5), red = smoothstep(0.0, 0.20, -field - 0.02), thread = (1.0 - smoothstep(0.02, 0.13, fine.r));
        float moons = max(max(sickle(q * vec2(0.62, 0.50), 0.018, 0.3), sickle(q * vec2(1.05, 0.90) + vec2(3.1, 1.7), 0.024, -0.2)), 0.84 * sickle(q * vec2(1.9, 1.7) + vec2(7.7, 4.3), 0.034, 0.4) * close);
        float h = 0.45 + 0.07 * hurts + 0.66 * field - 0.10 * red + 0.15 * thread * (0.5 + 0.5 * close); h = max(h, moons * (0.84 + 0.14 * hurts));
        float rim = max((1.0 - smoothstep(0.10, 0.34, left)), 0.85 * (1.0 - smoothstep(0.06, 0.24, flameFace))); h = max(h, rim * (0.74 + 0.20 * hurts)); // its end is the brightest of it (ep. 372)
        h *= 0.62 + 0.38 * smoothstep(0.0, 0.10, left); h = clamp(h, 0.05, 1.0); float thin = max(0.30 * red * hurts, full) * (1.0 - moons) * (1.0 - rim); there *= 1.0 - thin; // through the red of it one sees who is inside
        vec3 c = burning(h) * mix(vec3(1.0), vec3(1.10, 0.62, 0.34), min(1.0, thin * 1.9)); fragColor = Light > 0.5 ? shining(c, h, there) * vec4(vec3(0.60), 1.0) : over(c, there); return;
    }
    if (flameKind == 8) { // flameAt: along it, already run, and across it, in blocks; flameBorder: half its width there, and how deep it is notched; lead: how white; full: from its point to its tail; hot: a star, and then flameAt is its plane and full how far it reaches in thirds; inner: this is the lance itself, and how long it is in eighths
        float white = min(1.0, flameLook.r), tail = flameLook.g, along = flameLook.a * 8.0, left; bool whole = flameLook.a > 0.01;
        if (hot > 0.5) { // what opens where it strikes (ep. 372, 53.8 to 54.1 s): nine rays, wide where they begin and nothing where they end, melted in one shape
            float far = max(0.05, tail * 3.0), d = length(flameAt), a = atan(flameAt.y, flameAt.x + 1e-5); left = 0.19 * far - d;
            for (int k = 0; k < 9; k++) { float f = float(k), at = 6.2832 * (f + 0.75 * (chance(f) - 0.5)) / 9.0, reach = far * (0.42 + 0.58 * pow(chance(f + 20.0), 1.4)), ray = cos(a - at) > 0.0 && d < reach ? far * (0.105 + 0.060 * chance(f + 40.0)) * pow(1.0 - d / reach, 0.8) - d * abs(sin(a - at)) * 0.95 : -1.0, near = clamp(0.5 + (left - ray) / (0.12 * far), 0.0, 1.0); left = mix(ray, left, near) + 0.06 * far * near * (1.0 - near); }
            if (flameTorn > 0.01) left -= flameTorn * 0.24 * far;
            float there = smoothstep(0.0, max(0.045 * far, fwidth(left) * 1.5), left); if (there < 0.06) discard;
            float h = (0.57 + 0.40 * smoothstep(0.0, 0.15 * far, left) + 0.10 * white * (1.0 - min(1.0, d / far)) - 0.20 * smoothstep(0.35, 1.0, d / far) + 0.10 * (texture(Sampler0, flameAt * 0.07 + flameSeed * 0.11).b - 0.5)) * (0.62 + 0.38 * smoothstep(0.0, 0.05 * far, left));
            vec3 c = burning(clamp(h, 0.05, 1.0)); fragColor = Light > 0.5 ? shining(c, h, there) * vec4(vec3(0.62), 1.0) : over(c, there); return;
        }
        vec2 p = flameAt + vec2(flameSeed * 3.1, flameSeed * 5.3); vec4 wide = texture(Sampler0, p * vec2(0.055, 0.200)), fine = texture(Sampler0, p * vec2(0.110, 0.420) + vec2(0.37, 0.61));
        if (whole) { // one shape: its body and its barbs are melted together before anything is coloured, so that no piece has a border of its own over another
            float q = tail * along, size = min(1.0, along / 4.0), y = flameAt.y - 0.05 * sin(q * 1.3 - Time * 0.5) * smoothstep(0.1, 0.6, tail);
            left = (tail < 0.40 ? 0.010 + 0.36 * pow(tail / 0.40, 1.7) : 0.370 - 0.27 * pow((tail - 0.40) / 0.60, 1.25)) - abs(y);
            for (int k = 0; k < 4; k++) { float f = float(k), g = floor(Time / 3.0 + 0.37 * f), side = k == 0 || k == 2 ? 1.0 : -1.0, from = (0.95 + 0.58 * f + 0.18 * chance(f + g * 5.0)) * size, run = (1.30 + 0.60 * chance(f * 3.0 + g)) * size, lean = 0.34 + 0.16 * chance(f * 7.0 + g), e = clamp((q - from) / run, 0.0, 1.0);
                float line = side * ((0.10 + 0.25 * min(1.0, from * 0.5)) * 0.15 + (q - from) * lean * (1.15 - 0.35 * e)), barb = q > from && q < from + run ? 0.165 * pow(1.0 - e, 0.8) * smoothstep(0.0, 0.55, q - from) - abs(y - line) * 0.93 : -1.0, near = clamp(0.5 + 5.0 * (left - barb), 0.0, 1.0); left = mix(barb, left, near) + 0.10 * near * (1.0 - near); }
            left = min(left - 0.16 * smoothstep(0.45, 1.0, tail) * smoothstep(0.35, 0.75, fine.a), (along - q) * 0.35);
        } else left = flameBorder.x - abs(flameAt.y) - flameBorder.y * (0.35 + 0.65 * tail) * smoothstep(0.34, 0.78, 0.55 * wide.a + 0.45 * fine.b);
        if (flameTorn > 0.01) left = min(left, (1.02 - flameTorn * 1.06 - 0.62 * wide.b - 0.38 * fine.b) * 0.9);
        float half2 = whole ? 0.12 : flameBorder.x, there = smoothstep(0.0, max(max(0.002, min(0.025, half2 * 0.5)), fwidth(left) * 1.5), left); if (there < 0.12) discard;
        float deep = smoothstep(0.0, whole ? 0.30 : max(0.02, flameBorder.x), left), fold = smoothstep(0.52, 0.72, 0.62 * wide.b + 0.42 * fine.a) * (1.0 - 0.75 * deep) * (0.45 + 0.55 * smoothstep(0.1, 0.7, tail));
        float h = 0.60 + 0.36 * deep * max(white, whole ? 1.0 : 0.5) + 0.06 * (fine.b - 0.5) - 0.30 * fold; // almost white in its heart, and orange only in its folds
        h *= 0.46 + 0.54 * smoothstep(0.15, 1.0, left / max(0.004, min(0.055, half2 * 0.55))); h = clamp(h, 0.05, 1.0); // and then at once a strong orange: by day it is what sets it apart from the sky (ep. 372, 53.2 s)
        vec3 c = burning(h); fragColor = Light > 0.5 ? shining(c, h, there) * vec4(vec3(0.62), 1.0) : over(c, there); return;
    }
    bool band = flameKind == 0 || flameKind == 5; // 5: a curtain, whose veins stand upright as in ep. 371
    vec2 at = vec2(flameAt.x / 16.0, flameAt.y / 5.0) + vec2(flameSeed * 0.37, flameSeed * 0.61);
    if (flameKind == 5) at = at * vec2(0.50, 0.95) + vec2(0.0, flameSeed * 0.13);
    vec4 slow = texture(Sampler0, at * vec2(0.62, 0.55) + vec2(-Time * 0.0021, Time * 0.0012));
    at.y += (slow.b - 0.5) * 0.11; // the veins change shape as they run
    vec4 near = texture(Sampler0, at);
    float e = near.r * 0.62, e2 = near.g * 0.62, wide = smoothstep(0.30, 0.70, slow.b), dry = slow.a;
    bool behind = !gl_FrontFacing && inner > 0.001; // by the order of its corners: a shader pack works the normals out again

    // where it ends
    float border = flameBorder.x;
    if (band) {
        float side = flameAt.y > 0.0 ? 0.0 : 37.0, u = flameAt.x + side;
        border = flameBorder.x + flameBorder.y * (0.80 * tongue(u, 2.3) + 0.24 * tongue(u + 0.7, 0.74)) - abs(flameAt.y);
    }
    if (!band && flameBorder.y > 0.0) border -= flameBorder.y * (0.62 * near.a + 0.38 * (1.0 - min(1.0, near.r * 2.4)) + 0.5 * (slow.b - 0.5)); // a shell with teeth: its end is torn by its own veins, and never cut straight
    border -= 0.07 * smoothstep(0.35, 0.75, slow.b) * min(1.0, flameBorder.x * 2.0);
    float torn = behind ? max(flameTorn, inner) : flameTorn;
    if (behind && inner > 1.5) discard;
    float left = border, keep = 9.0;
    if (torn > 0.001) { keep = (0.66 - torn * 0.74 - e - (1.0 - wide) * 0.12) * 0.95; left = min(left, keep); }
    float there = smoothstep(0.0, max(clamp(flameBorder.x * 0.34, 0.006, 0.095), fwidth(left) * 1.5), left); if (there < 0.16) discard;

    // how hot
    float vein = mix(0.115, 0.25, full) * (0.10 + 1.40 * wide), fine = 1.0 - smoothstep(3.0, 13.0, flameDistance);
    float h = 0.36 + (vein - e) * mix(2.5, 1.9, full) + full * 0.21 + (slow.b - 0.5) * 0.52 + (dry - 0.5) * 0.16;
    h += 0.55 * (fine * 0.7 + 0.3) * ((vein - e2) * 2.0 - 0.05) * (1.0 - 0.5 * full); // a second drawing inside of the first: no flat patch
    if (flameKind == 5) h = mix(h, 0.66, 0.45) + 0.10 * (slow.b - 0.3); // a curtain is mostly light, with strands in it
    float low = 0.20 + 0.12 * full; h = min(h < low ? low + (h - low) * 0.22 : h, 0.80); // its dark is deep, and never flat
    h += 0.34 * (1.0 - smoothstep(0.0, vein * 0.55, e)) * smoothstep(0.55, 0.95, wide); // where the veins meet it burns out
    float edge = lead * (behind ? 0.72 : 1.0) + (slow.b - 0.5) * 0.75 + (dry - 0.5) * 0.35 + hot * 0.5; // the side that goes ahead
    h = max(h, smoothstep(0.10, 1.05, edge) * 1.02); if (behind) h -= 0.10 * (1.0 - min(1.0, lead));
    float deep = smoothstep(0.0, 1.0, left / max(0.05, band ? 0.42 * (flameBorder.x + 0.5 * flameBorder.y) : 0.4)); // from its border to its heart
    h *= mix(0.30 + 0.34 * min(1.0, edge) + 0.5 * min(1.0, hot * 1.6), 1.0, deep); h = clamp(h, 0.02, 1.0);
    vec3 color = burning(h);
    fragColor = Light > 0.5 ? shining(color, h, there) : over(color, there);
}
