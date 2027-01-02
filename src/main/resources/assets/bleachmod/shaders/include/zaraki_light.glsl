#version 150
// The power of Zaraki as light, and nothing else: white in the middle, lemon where it ends, no line around it (ep. 39, 201, 202 and 244). For zaraki_light.
// All of it is soft: colours go out multiplied by how much they cover.
uniform sampler2D Sampler0; // three long streaks, one in each colour
const vec3 HEART = vec3(1.00, 1.00, 0.95), PALE = vec3(0.985, 1.00, 0.66), LEMON = vec3(0.930, 0.950, 0.23), DEEP = vec3(0.60, 0.57, 0.05), HOLLOW = vec3(0.115, 0.098, 0.012), GOLD = vec3(0.90, 0.76, 0.07), OCHRE = vec3(0.64, 0.50, 0.03);
float hash1(float k) { return fract(sin(k * 12.9898) * 43758.5453); }
float hash2(float a, float b) { return fract(sin(a * 12.9898 + b * 78.233) * 43758.5453); }
vec3 rising(vec2 q, float run, float fine) { return texture(Sampler0, vec2(q.y * 0.16 - run, q.x * fine)).rgb; }
float soft(float a, float b, float v) { float k = clamp((v - a) / (b - a), 0.0, 1.0); return k * k * (3.0 - 2.0 * k); }
// 0 at the border of the shape, 1 well inside: lemon, pale, white.
vec3 lightOf(float inside) { return inside < 0.45 ? mix(LEMON, PALE, soft(0.0, 0.45, inside)) : mix(PALE, HEART, soft(0.45, 1.0, inside)); }
// One over the other, both already multiplied.
vec4 over(vec4 top, vec4 under) { return top + under * (1.0 - top.a); }

// ---- the face: q.y from 0 at the chin to 1 at the crown, q.x in the same measure ----
// form: how open the eyes are, how they slant, how open the mouth is, how far it has run down. show: how much of it came, how much has left, its number, 1 where flashes are not wanted.
float egg(vec2 p, vec2 r) { float k = length(p / r); return (k - 1.0) * min(r.x, r.y); }
float join(float a, float b, float k) { float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0); return mix(b, a, h) - k * h * (1.0 - h); }
mat2 turn(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }
vec4 zarakiFace(vec2 q, vec4 form, vec4 show, float time) {
    vec3 n = rising(q, -time * 0.006, 0.46), m = rising(q * vec2(1.0, 0.7) + 3.7, time * 0.011, 0.21);
    float low = 1.0 - soft(0.12, 0.72, q.y);
    vec2 p = q; // it runs: each streak has gone down by its own, more the lower it is
    p.y += form.w * (0.05 + 0.20 * low) * (n.r * 0.9 + m.g * 0.5 - 0.35); p.x += (m.r - 0.5) * 0.030 + (n.g - 0.5) * 0.012;
    float gape = form.z * 0.17, jaw = p.y + gape;
    float skull = join(egg(p - vec2(0.0, 0.665), vec2(0.400, 0.335)), egg(p - vec2(0.0, 0.44), vec2(0.315, 0.175)), 0.10);
    float chin = egg(vec2(p.x, jaw) - vec2(0.0, 0.17), vec2(0.225, 0.135)); float d = join(skull, chin, 0.11);
    d = join(d, max(abs(p.x) - 0.235, abs(p.y - 0.26 + gape * 0.5) - 0.07 - gape * 0.5), 0.09);
    // what is hollow
    float side = p.x < 0.0 ? -1.0 : 1.0; vec2 e = (vec2(abs(p.x), p.y) - vec2(0.170, 0.565)) * turn(form.y); e.y *= e.y > 0.0 ? 1.25 : 0.86; float eye = egg(e, vec2(0.130, 0.094) * form.x);
    vec2 v = vec2(abs(p.x) - 0.030, p.y - 0.400) * turn(-0.42); float nose = egg(v, vec2(0.030, 0.066)) * 1.0;
    float curve = 0.62 * p.x * p.x, roots = 0.300 - curve, floor_ = roots - 0.055 - gape * 1.06, mouth = max(max(p.y - roots, floor_ - p.y), abs(p.x) - 0.235 + 0.25 * max(0.0, roots - p.y)); mouth -= 0.008;
    // teeth, long and uneven, that end in a drop
    float cell = floor(p.x / 0.062 + 0.5), x = p.x - cell * 0.062, h = hash2(cell, 3.0), down = roots + 0.01 - p.y, long_ = (0.070 + 0.045 * h) * (1.0 - 0.9 * abs(p.x)) + form.w * 0.16 * h * h + form.z * 0.030, wide = 0.0275 * (1.0 - 0.50 * soft(0.25, 1.0, down / long_)) * (down > long_ ? 0.0 : sqrt(max(0.0, 1.0 - pow(clamp(down / long_, 0.0, 1.0), 6.0)))); float tooth = abs(x) - wide;
    float up = p.y - floor_, low_ = 0.040 + 0.022 * hash2(cell, 9.0), wide2 = 0.026 * (up > low_ ? 0.0 : sqrt(max(0.0, 1.0 - pow(clamp(up / low_, 0.0, 1.0), 4.0)))); tooth = min(tooth, abs(x) - wide2);
    float hole = min(min(eye, nose), max(mouth, -tooth * 1.2)); float fuzz = 0.010 + 0.014 * m.b;
    float body = 1.0 - soft(-0.030, 0.030, d), dark = body * (1.0 - soft(-fuzz, fuzz, hole));
    // bone: white, with its shade where it goes in, and streaks that never stay
    float deep = soft(-0.045, 0.085, -d + (n.b - 0.5) * 0.06), by = exp(-max(0.0, hole) / 0.022);
    float cheek = (1.0 - soft(0.0, 0.075, abs(p.y - 0.40 - 0.25 * abs(p.x)))) * soft(0.15, 0.27, abs(p.x));
    float heat = clamp(deep * (0.80 + 0.45 * n.r) - 0.26 * by - 0.34 * cheek * (0.4 + n.g), 0.0, 1.0); vec3 bone = mix(lightOf(heat), DEEP, clamp(0.55 * by * (1.0 - n.g) + 0.30 * cheek * n.b, 0.0, 0.6));
    // what runs down between the brow and the teeth: deep yellow, never a line (ep. 201); the brow and the bridge of the nose stay white
    vec3 f = texture(Sampler0, vec2(q.y * 0.060 + time * 0.0045 + 0.31, q.x * 0.30 + 0.17)).rgb, g = texture(Sampler0, vec2(q.y * 0.10 + time * 0.008, q.x * 0.72 + 0.53)).rgb; float ax = abs(p.x), band = (1.0 - soft(0.56, 0.90, p.y + 0.16 * (g.r - 0.5))) * soft(0.06, 0.20, p.y);
    float runs = soft(0.43, 0.72, f.r * 0.62 + g.g * 0.38 + 0.10 * form.w) * band * (0.35 + 0.65 * soft(0.02, 0.10, ax)), pits = (1.0 - soft(0.0, 0.085, abs(eye))) * 0.75 + cheek * 0.95 + (1.0 - soft(0.0, 0.05, abs(nose))) * 0.5, temple = soft(0.27, 0.40, ax) * (1.0 - soft(0.58, 0.84, p.y)) * 0.45;
    float shade = clamp(runs * 0.95 + pits * band * (0.45 + 0.7 * f.g) + temple * (0.2 + 0.8 * g.r), 0.0, 1.0) * soft(0.0, 0.055, -d + 0.03 * (n.r - 0.5)); bone = mix(bone, mix(GOLD, OCHRE, soft(0.45, 1.0, shade) * (0.45 + 0.55 * g.b)), soft(0.10, 0.85, shade) * 0.92);
    vec3 hollow = mix(HOLLOW, DEEP, 0.55 * soft(0.03, -0.005, -hole) + 0.10 * n.r);
    vec4 face = vec4(mix(bone, hollow, dark), 1.0) * body;
    // beyond the bone it only leaks, and climbs
    float out_ = max(0.0, d), leak = exp(-out_ / (0.045 + 0.085 * n.r * soft(0.2, 0.9, q.y))) * (0.50 + 0.45 * m.r) * (1.0 - soft(0.16, 0.235, out_)); vec4 halo = vec4(mix(LEMON, PALE, 0.45 * leak), 1.0) * leak * 0.80; face = over(face, halo);
    // it comes as stains and leaves as streaks that go up
    float when = 0.22 + 0.22 * m.g + 0.28 * n.b + 0.28 * n.r, here = soft(when - 0.24, when + 0.14, show.x * 1.30) * (1.0 - soft(when - 0.22, when + 0.22, show.y * 1.36 - 0.12 + 0.20 * (q.y - 0.5) * show.y));
    return face * here * soft(-0.13, 0.03, q.y + 0.10 * (n.b - 0.5));
}

// ---- a burst behind him: q from its middle, 1 is how far it goes. form: how sharp its points are, how white, how soft, how much of it is under him ----
vec4 zarakiBurst(vec2 q, vec4 form, vec4 show, float time) {
    float r = length(q), a = atan(q.x, q.y + form.w * 0.25), edge = 0.0; vec3 n = texture(Sampler0, vec2(r * 0.22 - time * 0.022, a * 0.95 + show.z * 0.37)).rgb;
    for (int k = 0; k < 2; k++) { // two turns of leaves, each grows, points and gives way to another
        float many = k == 0 ? 9.0 : 14.0, place = a / 6.28318 * many + float(k) * 0.37 + show.z, cell = floor(place), at = fract(place) - 0.5, age = time * (k == 0 ? 0.16 : 0.23) + hash2(cell, show.z + float(k)) * 7.0, turn_ = floor(age), run = fract(age), tip = 0.30 * (hash2(cell, turn_ + 31.0) - 0.5);
        float side = at < tip ? (at + 0.5) / (tip + 0.5) : (0.5 - at) / (0.5 - tip), leaf = pow(clamp(side, 0.0, 1.0), 1.15) * (0.35 + 0.65 * hash2(cell, turn_ + 7.0)) * sin(3.14159 * min(1.0, 0.18 + 0.82 * run)); edge = max(edge, leaf * (k == 0 ? 1.0 : 0.72));
    }
    float upward = 0.62 + 0.38 * soft(-0.9, 0.7, cos(a)), rim = (0.60 + form.x * 0.38 * edge) * upward, d = rim - r; float blur = 0.030 + 0.16 * form.z;
    float inside = clamp(d / (0.16 + 0.30 * form.z) + (n.r - 0.5) * 0.34 * (1.0 - 0.5 * form.y), 0.0, 1.0), cover = soft(-blur, blur * 0.8, d + (n.g - 0.5) * 0.03), leak = exp(-max(0.0, -d) / 0.085) * 0.42 * (0.4 + n.b) * (1.0 - soft(0.86, 1.0, r)) ;
    vec3 c = lightOf(clamp(inside * (0.45 + 0.75 * form.y), 0.0, 1.0)); vec4 o = vec4(c, 1.0) * cover * mix(1.0, 0.30 + 0.70 * inside, form.z); return over(o, vec4(LEMON, 1.0) * leak) * show.x;
}
// ---- the column: q in blocks, up from the floor. form: half its width, how far the threads go out, where it begins and where it ends ----
float bent(float v) { float f = fract(v); return (f < 0.5 ? f * 4.0 - 1.0 : 3.0 - f * 4.0); } // a line that turns at once
vec4 zarakiColumn(vec2 q, vec4 form, vec4 show, float time) {
    vec3 n = texture(Sampler0, vec2(q.y * 0.045 - time * 0.055, q.x * 0.16 + show.z * 0.1)).rgb; float from = soft(form.z - 0.25, form.z + 0.9, q.y + (n.b - 0.5) * 1.2), to = 1.0 - soft(form.w - 2.6, form.w, q.y + (n.g - 0.5) * 2.0), ends = from * to;
    float foot = exp(-max(0.0, q.y - form.z) / 0.5), w = form.x * (0.86 + 0.28 * n.r + 0.8 * foot) * (0.55 + 0.45 * ends), x = abs(q.x), cover = 1.0 - soft(w * 0.72, w * 1.16, x), inside = 1.0 - soft(w * 0.30, w * 1.05, x + (n.g - 0.5) * 0.22), leak = exp(-max(0.0, x - w) / (0.16 + 0.20 * n.b)) * 0.55;
    vec4 o = over(vec4(lightOf(inside), 1.0) * cover, vec4(mix(LEMON, PALE, 0.35), 1.0) * leak);
    for (int k = 0; k < (form.y > 0.1 ? 2 : 0); k++) { // two threads that go around it by corners, never by curves (ep. 39)
        float v = q.y * (0.285 + 0.020 * float(k)) - time * 0.030 + float(k) * 0.5 + show.z * 0.31, corner = floor(v * 2.0 + 0.5), wild = 0.56 + 0.64 * hash2(corner, float(k) + 2.0), place = bent(v + 0.012 * (n.r - 0.5)) * form.y * wild, slope = 4.0 * 0.285 * form.y * wild, away = abs(q.x - place) / sqrt(1.0 + slope * slope * 0.75), thick = 0.100 + 0.030 * n.g + 0.05 * hash2(corner, 5.0);
        float line = 1.0 - soft(thick * 0.75, thick * 1.35, away), glow = exp(-max(0.0, away - thick) / 0.11) * 0.55; vec4 t = over(vec4(lightOf(1.0 - soft(thick * 0.35, thick * 1.3, away)), 1.0) * line, vec4(LEMON, 1.0) * glow) ; o = over(t, o);
    }
    return o * ends * show.x * (form.y > 0.1 ? 1.0 - soft(form.y * 1.25, form.y * 1.55, x) : 1.0 - soft(w + 0.35, w + 0.75, x));
}
// ---- the cut: one stroke, wide and smooth. q.x along it, from where it began to where it ended, q.y across, from -1 to 1. form: how much of its width is gone, 1 for his own light and 0 for that of steel, where its start is by now, how straight its ends are ----
vec4 zarakiCut(vec2 q, vec4 form, vec4 show, float time) {
    float s = clamp((q.x - form.z) / max(0.02, 1.0 - form.z), 0.0, 1.0); vec3 n = texture(Sampler0, vec2(q.x * 0.30 - time * 0.01, q.y * 0.10 + show.z)).rgb;
    float taper = mix(pow(max(0.0, sin(3.14159 * pow(s, 0.80))), 0.72), min(1.0, min(s * 7.0, (1.0 - s) * 9.0)), form.w), w = 0.62 * taper * (1.0 - form.x) * (0.97 + 0.06 * n.r), x = abs(q.y + 0.10 * (1.0 - taper)); if (w < 0.004 || q.x < form.z) return vec4(0.0);
    float cover = 1.0 - soft(w * 0.80, w * 1.12 + 0.02, x), deep = 1.0 - x / max(w, 0.01), leak = exp(-max(0.0, x - w) / 0.13) * 0.60 * taper * (1.0 - soft(0.80, 1.0, x));
    float cold = clamp(soft(0.30, 1.0, s) * 0.85 + form.x * 0.75, 0.0, 1.0); // white where the blade came from, blue where it went and where it is old (ep. 20 of the War, 289)
    vec3 sky = mix(vec3(0.62, 0.93, 1.00), vec3(0.16, 0.42, 1.00), cold), steel = mix(sky, vec3(1.0), soft(0.02 + 0.50 * cold, 0.30 + 0.62 * cold, deep)), own = lightOf(soft(0.0, 0.55, deep)); vec3 c = mix(steel, own, form.y), far = mix(mix(vec3(0.45, 0.78, 1.0), vec3(0.10, 0.28, 0.95), cold), LEMON, form.y);
    return over(vec4(c, 1.0) * cover, vec4(far, 1.0) * leak) * show.x;
}
// ---- dust thrown up in points, dark at the foot and pale at the tips (ep. 202): q.x from -1 to 1, q.y up. form: how far up it is, how much is gone, its number, and how round it is in place of pointed. show: its colour, lit ----
vec4 zarakiCloud(vec2 q, vec4 form, vec4 show, float time) { // the same dust where it only rolls: a few round heaps
    vec3 n = texture(Sampler0, vec2(q.x * 0.34 + form.z * 0.17 + time * 0.0015, q.y * 0.10 + form.z * 0.31)).rgb; float d = 9.0, grow = 0.55 + 0.70 * form.x;
    for (int i = 0; i < 5; i++) { float h = hash2(float(i), form.z); vec2 c = vec2((float(i) - 2.0) * 0.30 + 0.12 * (h - 0.5), (0.20 + 0.42 * hash2(float(i), form.z + 3.0) * (1.0 - 0.14 * abs(float(i) - 2.0))) * grow); d = join(d, length(q - c) - (0.29 + 0.15 * h) * grow, 0.06); }
    d += (n.r - 0.5) * 0.12; float blur = 0.05 + 0.20 * form.y, cover = (1.0 - soft(-blur, blur, d)) * soft(0.0, 0.10, q.y), here = 1.0 - soft(0.30 + 0.5 * n.g - 0.15, 0.30 + 0.5 * n.g + 0.20, form.y), up = soft(0.05, 0.62 * grow, q.y + (n.b - 0.5) * 0.18);
    return vec4(min(show.rgb * mix(0.80, 1.34, up), vec3(1.0)), 1.0) * cover * here * mix(0.95, 0.60, form.y) * show.a;
}
vec4 zarakiDust(vec2 q, vec4 form, vec4 show, float time) {
    if (form.w > 0.5) return zarakiCloud(q, form, show, time);
    float a = atan(q.x, q.y + 0.42), r = length(vec2(q.x, q.y + 0.42)), high = form.x; vec3 n = texture(Sampler0, vec2(r * 0.22 - time * 0.004, a * 0.26 + form.z * 0.173)).rgb, m = texture(Sampler0, vec2(r * 0.10 + 0.5, a * 0.22 + form.z * 0.31)).rgb; float edge = 0.0;
    for (int k = 0; k < 2; k++) { float many = k == 0 ? 5.0 : 9.0, place = a * many / 2.0 + form.z * 1.7, cell = floor(place), f = fract(place), tall = 0.45 + 0.55 * hash2(cell, form.z + float(k)); edge = max(edge, (1.0 - pow(abs(f * 2.0 - 1.0), 1.7)) * tall * (k == 0 ? 1.0 : 0.85)); }
    float top = 0.42 + high * (0.64 + 0.28 * edge) * pow(max(0.0, cos(a * 1.02)), 1.15), d = top - r, blur = 0.115 + 0.16 * form.y, cover = soft(-blur, blur * 1.5, d + (n.g - 0.5) * 0.10) * soft(-0.02, 0.05, q.y) * (1.0 - soft(0.80, 1.0, abs(q.x)));
    float gone_ = soft(0.35 + 0.5 * m.r - 0.12, 0.35 + 0.5 * m.r + 0.14, form.y * 1.05), pale = clamp(1.0 - d / (0.36 + 0.16 * n.r), 0.0, 1.0); vec3 c = show.rgb * mix(0.90 + 0.05 * n.b, 1.26, pale); return vec4(min(c, vec3(1.0)), 1.0) * cover * (1.0 - gone_) * mix(0.90, 0.50, form.y) * (0.76 + 0.24 * pale) * show.a;
}
// ---- what hangs low around him: a mist that is lit, without any shape ----
vec4 zarakiMist(vec2 q, vec4 form, vec4 show, float time) { vec3 n = texture(Sampler0, vec2(q.x * 0.11 + time * 0.0035, q.y * 0.07 - time * 0.002 + show.z)).rgb; float k = exp(-dot(q * vec2(1.0, 1.35), q * vec2(1.0, 1.35)) * 2.6) * (1.0 - soft(0.75, 1.0, length(q))) * (0.45 + 0.75 * n.r); return vec4(mix(LEMON, PALE, 0.35 + 0.5 * k), 1.0) * k * show.x; }
// ---- the weight on a body: q.x from -1 to 1, q.y from the floor to the top. It comes down without any border ----
vec4 zarakiWeight(vec2 q, vec4 form, vec4 show, float time) {
    vec3 n = texture(Sampler0, vec2(q.y * 0.17 + time * 0.030, q.x * 0.13 + show.z)).rgb; float fall = soft(0.38, 0.86, n.r * 0.6 + n.g * 0.4), side = 1.0 - soft(0.20, 1.0, abs(q.x)), k = side * soft(0.0, 0.06, q.y) * (1.0 - soft(0.45, 1.0, q.y)) * (0.26 + 0.95 * fall);
    return vec4(lightOf(0.15 + 0.75 * fall * side), 1.0) * min(k, 0.9) * show.x;
}
vec4 zarakiLight(int kind, vec2 q, vec4 form, vec4 show, float time) { return kind == 0 ? zarakiFace(q, form, show, time) : kind == 1 ? zarakiBurst(q, form, show, time) : kind == 2 ? zarakiColumn(q, form, show, time) : kind == 3 ? zarakiCut(q, form, show, time) : kind == 4 ? zarakiDust(q, form, show, time) : kind == 5 ? zarakiMist(q, form, show, time) : zarakiWeight(q, form, show, time); }
