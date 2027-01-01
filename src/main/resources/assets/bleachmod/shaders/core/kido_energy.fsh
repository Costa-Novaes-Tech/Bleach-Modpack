#version 150
#moj_import <fog.glsl>
uniform sampler2D Sampler0; // tear, brush, flow
uniform sampler2D Sampler1; // colour by heat
uniform sampler2D Sampler2; // thick ice: bands, veins, strokes, dry strokes
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in float kidoDistance;
in vec4 kidoChannels;
in vec2 kidoUV;
in vec3 kidoNormal;
in vec3 kidoEye;
in float kidoTorn;
in float kidoFlow;
flat in int kidoKind;    // 0 any solid, 1 bar, 2 slab, 3 outline, 4 halo, 5 flat halo, 6 pen, 7 steel, 8 spindle, 9 halo of bar and spindle, 10 ball: a bar seen from its point, 11 dust, a soft veil, 12 spark, hot metal, 13 thick ice
flat in int kidoPalette; // 0 steel, 1 red, 2 yellow, 3 rose; 4 more: the frame of the blow, white and ink
flat in int kidoTint;    // white steel in other colours: 1 frost and cold air, 2 frost on the ground, 3 lacquered wood, 4 thick ice, 5 a dry brush on paper, 6 earth, 7 a bit of the floor, 8 the reiatsu of Zaraki
flat in vec3 kidoGround;
out vec4 fragColor;

vec3 tone(float heat, int row) { return texture(Sampler1, vec2(clamp(heat, 0.004, 0.996), (float(row) + 0.5) / 8.0)).rgb; }

// Two or three flat bands, as in the drawing: no gradient.
vec3 tinted(float heat) {
    if (kidoTint == 8) return heat > 0.74 ? vec3(1.0, 1.0, 0.894) : heat > 0.38 ? vec3(0.984, 0.914, 0.298) : heat > 0.17 ? vec3(0.812, 0.682, 0.118) : vec3(0.431, 0.341, 0.039);
    if (kidoTint == 5) return heat > 0.62 ? vec3(0.965, 0.949, 0.918) : heat > 0.36 ? vec3(0.851, 0.804, 0.714) : heat > 0.14 ? vec3(0.659, 0.584, 0.478) : vec3(0.290, 0.259, 0.220);
    if (kidoTint == 6) return mix(heat > 0.62 ? vec3(0.894, 0.867, 0.816) : heat > 0.36 ? vec3(0.741, 0.706, 0.651) : vec3(0.494, 0.463, 0.424), kidoGround * (heat > 0.62 ? 1.0 : heat > 0.36 ? 0.85 : 0.6), 0.35);
    if (kidoTint == 7) return kidoGround * (heat > 0.62 ? 1.0 : heat > 0.36 ? 0.78 : 0.55);
    if (kidoTint == 3) return heat > 0.5 ? vec3(0.294, 0.561, 0.518) : vec3(0.149, 0.329, 0.310);
    return heat > 0.62 ? vec3(0.984, 0.992, 1.0) : heat > 0.36 ? vec3(0.835, 0.902, 0.949) : vec3(0.576, 0.690, 0.776);
}

// Thick ice (ep. 48 and ch. 132): five flat tones that the light on each cut face chooses, long bands that run inside it, white strokes and veins where the light falls, dry ink in the shade, and a lit border.
vec3 ice(float h) {
    vec3 c = mix(vec3(0.141, 0.314, 0.435), vec3(0.226, 0.427, 0.546), smoothstep(0.0, 0.16, h));
    c = mix(c, vec3(0.282, 0.533, 0.682), smoothstep(0.16, 0.24, h));
    c = mix(c, vec3(0.316, 0.597, 0.764), smoothstep(0.24, 0.37, h));
    c = mix(c, vec3(0.525, 0.737, 0.831), smoothstep(0.37, 0.43, h));
    c = mix(c, vec3(0.546, 0.766, 0.864), smoothstep(0.43, 0.58, h));
    c = mix(c, vec3(0.733, 0.871, 0.918), smoothstep(0.58, 0.64, h));
    c = mix(c, vec3(0.755, 0.897, 0.946), smoothstep(0.64, 0.80, h));
    return mix(c, vec3(0.957, 0.984, 0.996), smoothstep(0.80, 0.86, h));
}
vec4 iceNoise(float along, float across, float run) { return (texture(Sampler2, vec2((along - run * kidoFlow * 4.0) / 16.0, across / 3.92699)) - 0.5) / 1.6 + 0.5; }
void thickIce() {
    int what = kidoPalette & 3;
    if (kidoKind == 3) { fragColor = linear_fog(vec4(vec3(0.071, 0.180, 0.278) * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor); return; }
    if (what > 0) { fragColor = linear_fog(vec4(what == 1 ? vec3(1.0, 0.169, 0.345) : what == 2 ? vec3(1.0, 0.835, 0.871) : vec3(0.071, 0.180, 0.278), 1.0), kidoDistance, FogStart, FogEnd, FogColor); return; }
    float left = texture(Sampler0, kidoUV * 0.31).r * 0.8 + 0.35 - kidoTorn;
    if (left < 0.0) discard;
    vec3 eye = normalize(kidoEye), face = normalize(cross(dFdx(kidoEye), dFdy(kidoEye)));
    if (dot(face, eye) < 0.0) face = -face;
    float light = 0.5 + 0.5 * dot(face, normalize(vec3(-0.14, 0.95, -0.22)));
    float band = iceNoise(kidoUV.x, kidoUV.y, 0.154).r, vein = iceNoise(kidoUV.x, kidoUV.y, 0.25).g, stroke = iceNoise(kidoUV.x, kidoUV.y, 0.32).b, dry = iceNoise(kidoUV.x, kidoUV.y, 0.054).a;
    float soft = fwidth(kidoUV.y); // far away the strokes would be thinner than a dot of the screen
    vec3 color = ice((kidoChannels.r * 2.0 - 0.6) * 0.62 + light * 0.40 + (band - 0.5) * 0.95 - 0.10);
    color = mix(color, vec3(0.141, 0.314, 0.435), smoothstep(0.57, 0.63, dry) * (1.0 - smoothstep(0.30, 0.62, light)) * kidoChannels.g * 0.75 * (1.0 - smoothstep(0.02, 0.08, soft)));
    float off = abs(vein - 0.5);
    color = mix(color, vec3(0.733, 0.871, 0.918), 0.30 * (1.0 - smoothstep(0.0, 0.085, off)));
    color = mix(color, vec3(0.957, 0.984, 0.996), 0.45 * (1.0 - smoothstep(0.0, 0.030, off)));
    color = mix(color, vec3(0.957, 0.984, 0.996), smoothstep(0.60, 0.645, stroke) * smoothstep(0.36, 0.60, light));
    color = mix(color, vec3(0.886, 0.965, 0.988), 0.80 * smoothstep(0.52, 0.90, 1.0 - abs(dot(normalize(normalize(kidoNormal) * 0.6 + face * 0.4), eye))));
    color = mix(color, vec3(1.0), kidoChannels.b);
    if (kidoTorn > 0.001) color = mix(vec3(0.957, 0.984, 0.996), color, smoothstep(0.0, 0.07, left));
    fragColor = linear_fog(vec4(color * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor);
}

void main() {
    if (kidoTint == 4 && (kidoKind == 13 || kidoKind == 3)) { thickIce(); return; }
    int art = kidoPalette & 3;
    bool struck = kidoPalette > 3;
    float fade = linear_fog_fade(kidoDistance, FogStart, FogEnd);
    float facing = abs(dot(normalize(kidoNormal), normalize(kidoEye)));
    float across = 1.0 - abs(kidoChannels.b * 2.0 - 1.0); // bars and spindles: 0 on the silhouette, 1 in the middle, whatever the angle
    if (kidoKind == 4 || kidoKind == 5 || kidoKind == 9) { // it stains the sky by day and shines at night
        float power = kidoKind == 4 ? facing * facing * facing * kidoChannels.b : kidoKind == 5 ? kidoChannels.r * kidoChannels.r * kidoChannels.b : smoothstep(0.0, 0.62, across) * kidoChannels.r;
        power *= fade;
        if (power < 0.004) discard;
        fragColor = vec4((kidoTint == 4 ? vec3(0.561, 0.816, 0.925) : kidoTint == 8 ? vec3(0.984, 0.914, 0.298) : kidoTint > 0 ? vec3(0.749, 0.894, 0.969) : tone((float(art) + 0.5) / 4.0, 4)) * power, power * 0.62) * ColorModulator;
        return;
    }
    if (kidoKind == 11) {
        vec3 lump = texture(Sampler0, kidoUV * 0.23 + vec2(kidoFlow, kidoFlow * 1.7)).rgb;
        float power = smoothstep(kidoTorn - 0.12, kidoTorn + 0.38, lump.r * 0.45 + lump.b * 0.25 + kidoChannels.r * 0.55) * smoothstep(0.0, 0.55, kidoChannels.r) * 0.62 * fade;
        if (power < 0.01) discard;
        fragColor = vec4((kidoTint > 0 ? mix(vec3(0.74, 0.82, 0.89), vec3(0.97, 0.985, 1.0), lump.r) : mix(vec3(0.60, 0.57, 0.53), vec3(0.90, 0.88, 0.84), lump.r)) * kidoChannels.b * power, power) * ColorModulator;
        return;
    }
    // What tears is fixed on the shape and slides a little with the current: holes open along the way it runs.
    vec3 still = texture(Sampler0, vec2(kidoUV.x * 0.42 + kidoFlow * 0.12, kidoUV.y)).rgb;
    float brush = texture(Sampler0, vec2(kidoUV.x * 0.16 + kidoFlow * 0.06, kidoUV.y * (kidoKind == 1 ? 0.5 : 1.0))).g;
    float fibre = kidoKind == 1 ? 0.8 : kidoKind == 7 ? 0.7 : 0.38;
    float left = mix(still.r, brush, fibre) * 0.46 + kidoChannels.g * 0.54 - kidoTorn;
    if (left < 0.0) discard;
    float torn = step(0.001, kidoTorn);
    vec3 ink = kidoTint == 0 ? tone((float(art) + 0.5) / 4.0, struck ? 7 : 5) : kidoTint == 2 ? vec3(0.173, 0.282, 0.384) : kidoTint == 8 ? vec3(0.137, 0.110, 0.016) : kidoTint > 4 ? vec3(0.090, 0.075, 0.063) : vec3(0.078, 0.125, 0.180);
    vec3 color;
    if (kidoKind == 3) {
        // A dry brush: solid by the shape, broken in fibres where it leaves it.
        float dry = texture(Sampler0, vec2(kidoUV.x * 0.22, kidoUV.y * 1.7 + 0.37)).g;
        if (dry > 0.50 + smoothstep(0.0, 0.34, facing) + kidoDistance * 0.03) discard;
        color = ink;
    } else if (kidoKind == 6) {
        color = ink;
    } else if (kidoKind == 12) {
        color = kidoChannels.r > 0.72 ? vec3(1.0, 0.953, 0.839) : kidoChannels.r > 0.4 ? vec3(1.0, 0.824, 0.478) : vec3(1.0, 0.541, 0.180);
    } else {
        if (kidoKind != 1 && kidoKind != 8) across = 1.0 - sqrt(max(0.0, 1.0 - facing * facing));
        float current = texture(Sampler0, vec2(kidoUV.x * (kidoKind == 1 ? 0.21 : 0.33) + kidoFlow, kidoUV.y * (kidoKind == 1 ? 1.0 : 0.75))).b - 0.5;
        float heat = kidoChannels.r;
        if (kidoKind == 1 || kidoKind == 10) heat = heat + (across - 0.42) * 1.04 + current * 0.10 * (0.3 + across);
        else if (kidoKind == 2) heat = heat * mix(0.50, 1.0, smoothstep(0.05, 0.40, facing)) + current * 0.26 * (1.15 - heat);
        else if (kidoKind == 7) heat = heat * mix(0.72, 1.0, max(smoothstep(0.0, 0.5, facing), smoothstep(0.80, 0.92, heat))) + (brush - 0.5) * 0.34 * (1.0 - heat);
        else heat = heat * mix(0.22, 1.0, smoothstep(0.02, 0.27, across)) + current * 0.24 * (1.2 - heat);
        if (struck) heat = heat > 0.34 ? 1.0 : 0.30;
        color = kidoTint > 0 ? tinted(heat) : tone(max(heat, 0.105), art);
        if (torn > 0.5 && kidoTint > 0) color = left < 0.022 ? ink : left < 0.06 ? tinted(kidoTint == 3 ? 0.0 : 0.2) : color;
        else if (torn > 0.5) color = left < 0.022 ? ink : left < 0.07 ? tone(0.24, art) : left < 0.105 ? tone(0.97, art) : color;
    }
    if (art == 0 && kidoKind != 12) color *= kidoChannels.b; // steel only gives back the light of the place
    fragColor = linear_fog(vec4(color * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor);
}
