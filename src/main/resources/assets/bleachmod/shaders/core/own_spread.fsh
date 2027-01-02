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
    // Nineteen dots, each weighing exp(-i * i / 24), in ten readings: one between two dots gives both of them, each with its share.
    fragColor = vec4(texture(From, place + Step * -9.000000).rgb * 0.0039642
        + texture(From, place + Step * -7.348645).rgb * 0.0230886
        + texture(From, place + Step * -5.387381).rgb * 0.0667298
        + texture(From, place + Step * -3.427596).rgb * 0.1391031
        + texture(From, place + Step * -1.468791).rgb * 0.2091889
        + texture(From, place + Step * 0.489585).rgb * 0.2269741
        + texture(From, place + Step * 2.448104).rgb * 0.1776889
        + texture(From, place + Step * 4.407333).rgb * 0.1003598
        + texture(From, place + Step * 6.367800).rgb * 0.0408887
        + texture(From, place + Step * 8.329967).rgb * 0.0120139, 1.0);
}
