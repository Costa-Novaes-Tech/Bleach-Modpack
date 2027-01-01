#version 150
// What shines, made smaller and spread.
uniform sampler2D From;
uniform vec2 Step; // one dot of From, along the way it is blurred
uniform vec2 Size; // one dot of From
uniform int Kind;  // 0 blur along Step, 1 half the size, 2 half the size and only what is bright
in vec2 place;
out vec4 fragColor;
vec3 bright(vec2 at) { vec3 c = texture(From, at).rgb; return c * clamp((max(c.r, max(c.g, c.b)) - 0.42) / 0.5, 0.0, 1.0); }
void main() {
    if (Kind > 0) {
        vec2 a = Size * 0.5, b = vec2(a.x, -a.y);
        fragColor = vec4(Kind == 2 ? (bright(place + a) + bright(place - a) + bright(place + b) + bright(place - b)) * 0.25
                : (texture(From, place + a).rgb + texture(From, place - a).rgb + texture(From, place + b).rgb + texture(From, place - b).rgb) * 0.25, 1.0);
        return;
    }
    vec3 sum = texture(From, place).rgb; float all = 1.0;
    for (int i = 1; i <= 9; i++) { float w = exp(-float(i * i) / 24.0); sum += (texture(From, place + Step * float(i)).rgb + texture(From, place - Step * float(i)).rgb) * w; all += 2.0 * w; }
    fragColor = vec4(sum / all, 1.0);
}
