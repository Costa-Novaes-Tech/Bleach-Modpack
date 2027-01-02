#version 150
// Who stands in the fire, or before it: a dark shape in which the face is still read, and around it an uneven thread that burns (ep. 371, 359 to 367 s; ep. 372, 34 to 50 s).
// It is laid over the finished picture, after every light: a lamp would wake up what has to stay dark.
uniform sampler2D Depth;
uniform sampler2D Own;   // the fire itself is never darkened
uniform sampler2D Veins;
uniform mat4 Back;       // from the screen to the world, around the camera
uniform float Time;
uniform float Thread;    // how wide the thread is at one block from the eyes, in heights of the screen
uniform int Many;
uniform vec4 Who0; uniform vec4 Who1; uniform vec4 Who2; uniform vec4 Who3; uniform vec4 Who4; uniform vec4 Who5; // the feet, and half of how wide
uniform vec4 How0; uniform vec4 How1; uniform vec4 How2; uniform vec4 How3; uniform vec4 How4; uniform vec4 How5; // how tall, how dark, how lit its thread
in vec2 place;
out vec4 fragColor;
vec3 found(vec2 at) { vec4 p = Back * vec4(vec3(at, textureLod(Depth, at, 0.0).r) * 2.0 - 1.0, 1.0); return p.xyz / p.w; }
vec2 inside(vec3 at, vec4 who, vec4 how) {
    vec3 off = at - who.xyz; if (off.y < 0.04 || off.y > how.x) return vec2(0.0);
    return how.yz * (1.0 - smoothstep(who.w * 0.72, who.w, length(off.xz))) * smoothstep(0.04, 0.12, off.y);
}
void main() {
    if (textureLod(Depth, place, 0.0).r >= 1.0) discard;
    vec3 at = found(place); vec2 k = inside(at, Who0, How0);
    if (Many > 1) k = max(k, inside(at, Who1, How1)); if (Many > 2) k = max(k, inside(at, Who2, How2)); if (Many > 3) k = max(k, inside(at, Who3, How3)); if (Many > 4) k = max(k, inside(at, Who4, How4)); if (Many > 5) k = max(k, inside(at, Who5, How5));
    k *= 1.0 - textureLod(Own, place, 0.0).a; if (k.x < 0.01) discard;
    float far = length(at); vec2 size = vec2(textureSize(Depth, 0)), dot1 = 1.0 / size; float uneven = textureLod(Veins, at.xy * 0.23 + at.z * 0.17 + vec2(0.0, -Time * 0.012), 0.0).b;
    float wide = clamp(Thread * size.y / max(far, 0.3), 1.6, 13.0) * (0.45 + 1.1 * uneven), lit = 0.0;
    for (int i = 0; i < 8; i++) { // is the end of this body near, on any side?
        float a = float(i) * 0.7853982; vec2 way = vec2(cos(a), sin(a)) * dot1 * wide;
        lit += step(far + 0.40, length(found(place + way))) + 0.5 * step(far + 0.40, length(found(place + way * 0.5)));
    }
    lit = smoothstep(0.3, 2.8, lit) * k.y * (0.70 + 0.30 * sin(Time * 0.7 + uneven * 19.0));
    vec3 thread = mix(vec3(0.90, 0.20, 0.025), vec3(1.0, 0.66, 0.16), smoothstep(0.35, 0.95, lit));
    fragColor = vec4(vec3(0.125, 0.020, 0.010) * k.x * (1.0 - lit) + thread * lit, 1.0 - (1.0 - k.x) * (1.0 - lit));
}
