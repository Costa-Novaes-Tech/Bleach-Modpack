#version 150
// Frost that closes over the border of the picture while the Shikai of Hyorinmaru is released (the anime of today, against Cang Du: from the border inward, with a torn front). It grows as grains of frost, and breaks plate by plate.
// The middle stays free, and so do the corner of the bars and the place of the techniques.
uniform sampler2D Noise;
uniform vec2 Shape;    // width and height against the smaller of them
uniform float Closed;  // 0 none, 1 as far in as it goes
uniform float Broken;  // ticks since it cracked; less than 0: not yet
uniform float Power;
uniform float Day;
uniform float Flash;
in vec2 place;
out vec4 fragColor;
vec2 rnd(vec2 c) { return fract(sin(vec2(dot(c, vec2(127.1, 311.7)), dot(c, vec2(269.5, 183.3)))) * 43758.5453); }
// How far in from the border, in heights of the picture, and how deep the frost may go there.
float inward(vec2 p) { vec2 d = min(p, 1.0 - p) * Shape; return min(d.x, d.y) - 0.10 * (1.0 - smoothstep(0.0, 0.34, max(d.x, d.y))) * smoothstep(0.0, 0.05, 0.34 - max(d.x, d.y)); }
float room(vec2 p) {
    float low = (1.0 - smoothstep(0.24, 0.34, abs(p.x - 0.5))) * (1.0 - smoothstep(0.16, 0.30, p.y)); // techniques
    float bars = (1.0 - smoothstep(0.40, 0.52, p.x)) * smoothstep(0.66, 0.80, p.y);                     // life, reiatsu and stamina
    return 0.112 * (1.0 - 0.97 * max(low, bars));
}
float noise(vec2 p) { return texture(Noise, p).r; }
void main() {
    vec2 q = place * Shape; float deep = room(place);
    if (deep < 0.004) { fragColor = vec4(0.0); return; }
    float wide = noise(q * 0.60 + 0.13), mid = noise(q.yx * 2.1 + 0.41), small = noise(q * 7.3 + 0.77), grain = noise(q.yx * 19.0 + 0.29);
    float in0 = inward(place), torn = ((wide - 0.45) * 0.085 + (mid - 0.45) * 0.070 + (small - 0.45) * 0.050 + (grain - 0.45) * 0.022) * smoothstep(0.0, 0.112, deep);
    float front = Closed * deep * 1.12 - in0 + torn * smoothstep(0.0, 0.25, Closed);     // more than 0: the frost is here already
    if (front <= 0.0) { fragColor = vec4(0.0); return; }
    float lace = 1.0 - smoothstep(0.004, 0.016, front), old = smoothstep(0.0, 0.16, front);
    float tone = 0.47 + (mid - 0.45) * 0.50 + (small - 0.45) * 0.85 + (grain - 0.45) * 0.95;
    vec3 color = mix(vec3(0.122, 0.290, 0.490), vec3(0.553, 0.788, 0.910), smoothstep(0.14, 0.44, tone));
    color = mix(color, vec3(0.945, 0.988, 1.0), smoothstep(0.44, 0.66, tone));
    color = mix(color, vec3(1.0), 0.9 * lace);
    float cover = smoothstep(0.0, 0.006, front) * mix(0.16 + 0.30 * smoothstep(0.34, 0.66, tone), 0.66, old);
    cover = max(cover, lace * 0.60 * smoothstep(0.0, 0.003, front));
    if (Broken >= 0.0) {                                                                  // plates, each with its own hour
        vec2 p = q * 7.0, cell = floor(p), one = vec2(0.0), at = vec2(0.0); float near = 9.0, next = 9.0;
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 c = cell + vec2(x, y), h = c + 0.5 + 0.48 * (2.0 * rnd(c) - 1.0), v = h - p; float d = dot(v, v); if (d < near) { next = near; near = d; one = c; at = h; } else if (d < next) next = d; }
        float gone = smoothstep(0.0, 2.8, Broken - 3.0 * rnd(one + 7.3).x), crack = sqrt(next) - sqrt(near), open = 0.012 + 0.42 * gone;
        cover *= smoothstep(0.0, 0.5, Broken) * smoothstep(open - 0.03, open + 0.01, crack) * (1.0 - gone) + 1.0 - smoothstep(0.0, 0.5, Broken);
        color = mix(color, vec3(1.0), 0.40 * Flash * (1.0 - smoothstep(0.0, 1.6, Broken)) + 0.6 * (1.0 - smoothstep(open, open + 0.07, crack)));
    }
    cover *= Power;
    fragColor = vec4(color * mix(vec3(0.33, 0.43, 0.58), vec3(1.0), Day) * cover, cover);
}
