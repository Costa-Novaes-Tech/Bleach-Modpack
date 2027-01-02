#version 150
// What the fire does to everything else: the air burns to copper (ep. 55), trembles over the heat, and the ground that it touched is dry, black and cracked, with embers in the cracks.
uniform sampler2D Scene;
uniform sampler2D Depth;
uniform sampler2D Own;   // what shines by itself is left as it is
uniform sampler2D Veins;
uniform mat4 Back;       // from the screen to the world, around the camera
uniform vec3 Cam;        // where the camera is, inside a square of 64 blocks
uniform float Time;
uniform vec2 Burnt;      // how much of the sky and of what is far, and of what is near
uniform float Shimmer;
uniform int Scorches;
uniform int Simple;      // only the ground, laid over the picture: nothing of it has to be read
uniform float Night;     // 1 in the dark: there a great fire lights all that is around it
uniform vec4 Heat0; uniform vec4 Heat1; uniform vec4 Heat2; // a column of hot air: where its foot is and how wide it is
uniform vec4 Mark0; uniform vec4 Mark1; uniform vec4 Mark2; uniform vec4 Mark3; uniform vec4 Mark4; uniform vec4 Mark5; uniform vec4 Mark6; uniform vec4 Mark7; uniform vec4 Mark8; uniform vec4 Mark9; uniform vec4 Mark10; uniform vec4 Mark11; // burnt ground: its middle and its radius
uniform vec4 Glow0; uniform vec4 Glow1; uniform vec4 Glow2; uniform vec4 Glow3; uniform vec4 Glow4; uniform vec4 Glow5; uniform vec4 Glow6; uniform vec4 Glow7; uniform vec4 Glow8; uniform vec4 Glow9; uniform vec4 Glow10; uniform vec4 Glow11; // what is clean in its middle, how black, how lit its cracks, seed
uniform vec4 Arc0; uniform vec4 Arc1; // a mark that is only a sector: where its middle looks, how far its front has gone from there in degrees, and which mark it is
in vec2 place;
out vec4 fragColor;
float small = 0.0; // which copy of the picture: these reads are inside of branches, where the card cannot tell by itself
vec4 vein(vec2 at) { return textureLod(Veins, at, small); }
vec3 found(vec2 at) { vec4 p = Back * vec4(vec3(at, texture(Depth, at).r) * 2.0 - 1.0, 1.0); return p.xyz / p.w; }
float heat(vec3 way, float far, vec4 from) {
    if (from.w <= 0.0) return 0.0;
    float flat2 = max(1e-4, dot(way.xz, way.xz)), t = clamp(dot(from.xz, way.xz) / flat2, 0.0, far); // where this line of sight passes closest
    float off = length(from.xz - way.xz * t), up = way.y * t - from.y;
    return (1.0 - smoothstep(from.w * 0.6, from.w * 1.5, off)) * smoothstep(-1.0, 0.5, up) * (1.0 - smoothstep(from.w * 0.8, from.w * 2.6 + 3.0, up));
}
float lights(vec3 at, vec4 from) { if (from.w < 2.0) return 0.0; float d = length(at - from.xyz - vec3(0.0, from.w * 0.5, 0.0)) / (from.w * 4.4); d = max(0.0, 1.0 - d); return d * d; }
float sector(vec2 off, vec4 arc, float jag) { // its right border is where it began, 70 degrees from the middle, and the other where the front is now
    float a = degrees(atan(off.x * arc.y - off.y * arc.x, dot(off, arc.xy))) + jag; return smoothstep(-77.0, -69.0, a) * (1.0 - smoothstep(arc.z - 5.0, arc.z + 1.0, a));
}
vec2 burn(vec3 at, vec4 mark, vec4 glow, int which) {
    vec3 off = at - mark.xyz; if (abs(off.y) > min(2.2, 0.35 + mark.w * 0.3)) return vec2(0.0); float r = length(off.xz);
    vec4 n = vein( (at.xz + Cam.xz) / (mark.w > 2.0 ? 21.333333 : 5.333333) + glow.w); r += (n.b - 0.5) * mark.w * 0.55;
    float k = (1.0 - smoothstep(mark.w * 0.72, mark.w, r)) * (glow.x > 0.0 ? smoothstep(glow.x * 0.75, glow.x * 1.15, r) : 1.0);
    if (which == int(Arc0.w) - 1) k *= sector(off.xz, Arc0, (n.b - 0.5) * 22.0); else if (which == int(Arc1.w) - 1) k *= sector(off.xz, Arc1, (n.b - 0.5) * 22.0);
    return vec2(k * glow.y, k * glow.z);
}
void main() {
    float depth = texture(Depth, place).r, own = texture(Own, place).a; vec3 at = found(place); float far = length(at); small = clamp(log2(far / 9.0), 0.0, 4.0); vec3 way = at / max(far, 1e-4);
    vec2 from = place;
    if (Shimmer > 0.0) {
        float h = max(heat(way, far, Heat0), max(heat(way, far, Heat1), heat(way, far, Heat2))) * Shimmer;
        if (h > 0.01) { vec2 q = place * vec2(2.1, 1.3); vec2 w = vec2(vein( q + vec2(0.0, -Time * 0.011)).b, vein( q * 1.7 + vec2(0.31, -Time * 0.017)).b) - 0.5; from = clamp(place + w * vec2(0.0075, 0.0045) * h * (1.0 - own), 0.001, 0.999); }
    }
    vec3 c = vec3(0.0); if (Simple == 0) c = own > 0.5 ? texture(Scene, place).rgb : texture(Scene, from).rgb;
    float still = 1.0 - smoothstep(0.50, 1.0, own); // the thin border of the fire burns with the air behind it
    // the ground
    if (Scorches > 0 && depth < 1.0) {
        vec2 b = burn(at, Mark0, Glow0, 0);
            if (Scorches > 1) b = max(b, burn(at, Mark1, Glow1, 1)); if (Scorches > 2) b = max(b, burn(at, Mark2, Glow2, 2)); if (Scorches > 3) b = max(b, burn(at, Mark3, Glow3, 3));
            if (Scorches > 4) b = max(b, burn(at, Mark4, Glow4, 4)); if (Scorches > 5) b = max(b, burn(at, Mark5, Glow5, 5)); if (Scorches > 6) b = max(b, burn(at, Mark6, Glow6, 6)); if (Scorches > 7) b = max(b, burn(at, Mark7, Glow7, 7));
            if (Scorches > 8) b = max(b, burn(at, Mark8, Glow8, 8)); if (Scorches > 9) b = max(b, burn(at, Mark9, Glow9, 9)); if (Scorches > 10) b = max(b, burn(at, Mark10, Glow10, 10)); if (Scorches > 11) b = max(b, burn(at, Mark11, Glow11, 11));
        if (b.x > 0.01) { vec2 dot1 = 1.0 / vec2(textureSize(Depth, 0)); vec3 r = found(place + vec2(dot1.x, 0.0)) - at, l = at - found(place - vec2(dot1.x, 0.0)), u = found(place + vec2(0.0, dot1.y)) - at, d = at - found(place - vec2(0.0, dot1.y));
        vec3 face = normalize(cross(dot(r, r) < dot(l, l) ? r : l, dot(u, u) < dot(d, d) ? u : d));
        if (abs(face.y) > 0.8) {
            {
                vec2 w = at.xz + Cam.xz; vec4 a = vein( w / 10.666667), s = vein( vec2(w.y, w.x) / 5.333333 + 0.4); // cracks that run both ways
                float crack = min(a.r, s.r * 1.3), luma = Simple > 0 ? 0.45 : dot(c, vec3(0.299, 0.587, 0.114)); vec3 coal = vec3(0.105, 0.078, 0.068) * (0.55 + luma * 1.3) * (0.8 + 0.5 * a.b);
                float black = b.x * smoothstep(0.0, 0.35, b.x + a.b * 0.5) * still, lit = b.y * (0.55 + 0.45 * sin(a.b * 19.0 + Time * 0.11)), line = (1.0 - smoothstep(0.008, 0.022 + 0.046 * lit, crack)) * smoothstep(0.30, 0.62, a.b + 0.25 * b.y), hot = line * min(1.0, lit * 1.5) * still;
                vec3 ember = mix(vec3(0.62, 0.11, 0.03), vec3(1.0, 0.60, 0.20), smoothstep(0.45, 1.0, line * lit)), near = vec3(0.55, 0.16, 0.04) * (1.0 - smoothstep(0.0, 0.34, crack)) * lit * 0.20 * smoothstep(0.30, 0.62, a.b) * still;
                if (Simple > 0) { fragColor = vec4(coal * black * (1.0 - hot) + ember * hot + near, 1.0 - (1.0 - black) * (1.0 - hot)); return; }
                c = mix(mix(c, coal, black), ember, hot) + near;
            }
        }
    }
    }
    if (Simple > 0) discard;
    if (Night > 0.02 && depth < 1.0) { float l = max(lights(at, Heat0), max(lights(at, Heat1), lights(at, Heat2))) * Night * still; c += vec3(1.0, 0.50, 0.20) * (dot(c, vec3(0.3, 0.6, 0.1)) * 4.2 + 0.035) * l * (1.0 - c) * (0.94 + 0.06 * sin(Time * 0.9)); }
    // the air: what is far burns first, and the sky most of all
    float k = (depth >= 1.0 ? Burnt.x : mix(Burnt.y, Burnt.x, smoothstep(6.0, 46.0, far))) * still;
    if (k > 0.003) {
        float luma = dot(c, vec3(0.299, 0.587, 0.114)); float up = depth >= 1.0 ? smoothstep(-0.05, 0.75, way.y) : 0.0; vec3 copper = mix(vec3(0.062, 0.014, 0.010), vec3(0.82, 0.31, 0.105), smoothstep(0.02, 1.0, luma * (1.0 - 0.55 * up))) * (0.35 + 0.65 * smoothstep(0.0, 0.25, luma)) + (depth >= 1.0 ? vec3(0.250, 0.048, 0.012) * (1.0 - up) * (1.0 - smoothstep(0.05, 0.4, luma)) : vec3(0.0)); // darker over him, lit low on the horizon
        copper *= 1.0 - 0.60 * smoothstep(0.02, 0.20, own); // behind that border there is smoke, and no clear line of sky
        float keep = smoothstep(0.10, 0.38, c.r - max(c.g * 0.75, c.b)); // what is already warm is kept
        c = mix(c * mix(vec3(1.0), vec3(1.04, 0.74, 0.52), min(1.0, k * 1.6)), copper, smoothstep(0.18, 0.95, k) * (1.0 - 0.7 * keep));
    }
    fragColor = vec4(c, 1.0);
}
