#version 150
// The thick ice of Hyorinmaru, for two programs: kido_energy, which may leave holes in it, and kido_whole, which never does.
// A program that may leave a hole makes the card paint also what is hidden behind other ice; most of the ice has none.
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
// The flowers of the Bankai: the same cut crystal, in violet.
vec3 violet(float h) {
    vec3 c = mix(vec3(0.196, 0.125, 0.420), vec3(0.247, 0.165, 0.490), smoothstep(0.0, 0.22, h));
    c = mix(c, vec3(0.361, 0.290, 0.663), smoothstep(0.24, 0.33, h));
    c = mix(c, vec3(0.482, 0.420, 0.820), smoothstep(0.42, 0.50, h));
    c = mix(c, vec3(0.647, 0.643, 0.875), smoothstep(0.62, 0.70, h));
    return mix(c, vec3(0.914, 0.902, 1.0), smoothstep(0.84, 0.92, h));
}
vec4 iceNoise(float along, float across, float run) { return (texture(Sampler2, vec2((along - run * kidoFlow * 4.0) / 16.0, across / 3.92699)) - 0.5) / 1.6 + 0.5; }
void thickIce() {
    int what = kidoPalette & 3;
    bool flower = kidoTint == 9;
    if (kidoKind == 3) { fragColor = linear_fog(vec4((flower ? vec3(0.129, 0.078, 0.298) : vec3(0.071, 0.180, 0.278)) * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor); SHINES(linear_fog(vec4((flower ? vec3(0.129, 0.078, 0.298) : vec3(0.071, 0.180, 0.278)) * LightTint.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor)); return; }
    if (what > 0) { fragColor = linear_fog(vec4(what == 1 ? vec3(1.0, 0.169, 0.345) : what == 2 ? vec3(1.0, 0.835, 0.871) : vec3(0.071, 0.180, 0.278), 1.0), kidoDistance, FogStart, FogEnd, FogColor); SHINES(linear_fog(vec4(what == 1 ? vec3(1.0, 0.169, 0.345) : what == 2 ? vec3(1.0, 0.835, 0.871) : vec3(0.071, 0.180, 0.278), 1.0), kidoDistance, FogStart, FogEnd, FogColor)); return; }
    float left = 1.0;
#ifdef KIDO_HOLES
    if (kidoTorn > 0.001) { left = texture(Sampler0, kidoUV * 0.31).r * 0.8 + 0.35 - kidoTorn; if (left < 0.0) discard; }
#endif
    vec3 eye = normalize(kidoEye), face = normalize(cross(dFdx(kidoEye), dFdy(kidoEye)));
    if (dot(face, eye) < 0.0) face = -face;
    float light = 0.5 + 0.5 * dot(face, normalize(vec3(-0.14, 0.95, -0.22)));
    float band = iceNoise(kidoUV.x, kidoUV.y, 0.154).r, vein = iceNoise(kidoUV.x, kidoUV.y, 0.25).g, stroke = iceNoise(kidoUV.x, kidoUV.y, 0.32).b, dry = iceNoise(kidoUV.x, kidoUV.y, 0.054).a;
    float soft = fwidth(kidoUV.y); // far away the strokes would be thinner than a dot of the screen
    float shade = (kidoChannels.r * 2.0 - 0.6) * 0.62 + light * 0.40 + (band - 0.5) * 0.95 - 0.10;
    if (flower) {
        vec3 cut = violet(shade);
        cut = mix(cut, vec3(0.780, 0.765, 0.950), 0.55 * (1.0 - smoothstep(0.0, 0.040, abs(vein - 0.5))));
        cut = mix(cut, vec3(0.890, 0.875, 1.0), 0.65 * smoothstep(0.55, 0.92, 1.0 - abs(dot(face, eye))));
        cut = mix(cut, vec3(1.0), kidoChannels.b);
        if (kidoTorn > 0.001) cut = mix(vec3(0.914, 0.902, 1.0), cut, smoothstep(0.0, 0.09, left));
        fragColor = linear_fog(vec4(cut * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor); SHINES(linear_fog(vec4(cut * LightTint.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor));
        return;
    }
    vec3 color = ice(shade);
    color = mix(color, vec3(0.141, 0.314, 0.435), smoothstep(0.57, 0.63, dry) * (1.0 - smoothstep(0.30, 0.62, light)) * kidoChannels.g * 0.75 * (1.0 - smoothstep(0.02, 0.08, soft)));
    float off = abs(vein - 0.5);
    color = mix(color, vec3(0.733, 0.871, 0.918), 0.30 * (1.0 - smoothstep(0.0, 0.085, off)));
    color = mix(color, vec3(0.957, 0.984, 0.996), 0.45 * (1.0 - smoothstep(0.0, 0.030, off)));
    color = mix(color, vec3(0.957, 0.984, 0.996), smoothstep(0.60, 0.645, stroke) * smoothstep(0.36, 0.60, light));
    color = mix(color, vec3(0.886, 0.965, 0.988), 0.80 * smoothstep(0.52, 0.90, 1.0 - abs(dot(normalize(normalize(kidoNormal) * 0.6 + face * 0.4), eye))));
    color = mix(color, vec3(1.0), kidoChannels.b);
    if (kidoTorn > 0.001) color = mix(vec3(0.957, 0.984, 0.996), color, smoothstep(0.0, 0.07, left));
    fragColor = linear_fog(vec4(color * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor); SHINES(linear_fog(vec4(color * LightTint.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor));
}

// The crystal of the Bankai, as in the anime of today: deep blue in the shade, cyan in the middle, almost white where an edge takes the light. Each face has its own tone; cracks and stains lie behind it and move with who looks, so that it has a depth.
vec3 depth(float h) {
    vec3 c = mix(vec3(0.039, 0.122, 0.333), vec3(0.086, 0.306, 0.647), smoothstep(0.02, 0.26, h));
    c = mix(c, vec3(0.204, 0.573, 0.871), smoothstep(0.24, 0.46, h));
    c = mix(c, vec3(0.522, 0.843, 0.965), smoothstep(0.44, 0.64, h));
    return mix(c, vec3(0.925, 0.988, 1.0), smoothstep(0.62, 0.88, h));
}
void crystal() {
    if (kidoKind == 3) { fragColor = linear_fog(vec4(vec3(0.043, 0.133, 0.345) * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor); SHINES(linear_fog(vec4(vec3(0.043, 0.133, 0.345) * LightTint.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor)); return; }
    vec3 alight = mix(mix(vec3(0.20, 0.50, 0.80), vec3(0.88, 0.96, 1.0), smoothstep(0.30, 0.66, kidoChannels.r)), vec3(1.0), kidoChannels.b); // only for its light, which is blurred: no need of what is inside
    if (ColorModulator.a < 0.75) { fragColor = vec4(alight * ColorModulator.rgb, 1.0); return; }
    SHINES(vec4(alight * LightTint.rgb, 1.0));
    float left = 1.0;
#ifdef KIDO_HOLES
    if (kidoTorn > 0.001) { left = texture(Sampler0, kidoUV * 0.31).r * 0.8 + 0.35 - kidoTorn; if (left < 0.0) discard; }
#endif
    vec3 eye = normalize(kidoEye), face = normalize(cross(dFdx(kidoEye), dFdy(kidoEye)));
    if (dot(face, eye) < 0.0) face = -face;
    float light = 0.5 + 0.5 * dot(face, vec3(-0.140, 0.955, -0.221)), side = 1.0 - dot(face, eye);
    vec2 inside = kidoUV * 0.27 + eye.xz * 0.17 + vec2(kidoFlow * 0.011, eye.y * 0.12);
    float near = texture(Sampler0, inside).r, far = texture(Sampler0, inside.yx * 2.1 + eye.zy * 0.24 + 0.37).r;
    float heat = kidoChannels.r * 2.0 - 0.6;
    float fine = 1.0 - smoothstep(0.03, 0.12, fwidth(kidoUV.x) + fwidth(kidoUV.y)); // from far away only the tones of the faces are left
    float h = heat * 0.74 + light * 0.44 + ((near - 0.45) * 0.34 + (far - 0.45) * 0.20) * (0.35 + 0.65 * fine) + 0.02;
    vec3 color = depth(h);
    color = mix(color, color * vec3(0.40, 0.62, 0.86), 0.55 * fine * (1.0 - smoothstep(0.02, 0.14, near))); // a crack
    color = mix(color, vec3(0.80, 0.965, 1.0), 0.55 * fine * smoothstep(0.78, 0.96, far) * smoothstep(0.2, 0.5, h)); // a stain that gives back the light
    color = mix(color, vec3(0.663, 0.925, 1.0), 0.55 * smoothstep(0.45, 0.95, side));
    float e = kidoChannels.a;
    if (e > 0.05) { float w = min(e - 0.1, 1.0 - e), thin = fwidth(e); color = mix(color, vec3(0.94, 0.995, 1.0), (0.30 + 0.62 * light) * (1.0 - smoothstep(0.02, 0.05 + thin * 1.3, w))); } // the long edges
    color = mix(color, vec3(1.0), kidoChannels.b);
    if (kidoTorn > 0.001) color = mix(vec3(0.925, 0.988, 1.0), color, smoothstep(0.0, 0.07, left));
    fragColor = linear_fog(vec4(color * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor);
}

// The dragon of the Shikai, painted as the one of the anime of today: two zones with a dry, torn border between them, almost white where light falls and navy under it. The lit one is mottled; the dark one holds cyan patches, pale threads and depth; every edge that is cut takes a thin white line.
void wyrm() {
    if (kidoKind == 3) { fragColor = linear_fog(vec4(vec3(0.047, 0.157, 0.400) * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor); SHINES(linear_fog(vec4(vec3(0.047, 0.157, 0.400) * LightTint.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor)); return; }
    vec3 alight = mix(mix(vec3(0.040, 0.180, 0.420), vec3(0.82, 0.94, 1.0), smoothstep(-0.10, 0.42, normalize(kidoNormal).y * 0.62 + (kidoChannels.r * 2.0 - 1.1) * 0.95 - 0.10)), vec3(1.0), kidoChannels.b); // only for its light, which is blurred: the shade gives almost none, or it would be washed out
    if (ColorModulator.a < 0.75) { fragColor = vec4(alight * ColorModulator.rgb, 1.0); return; }
    SHINES(vec4(alight * LightTint.rgb, 1.0));
    float left = 1.0;
#ifdef KIDO_HOLES
    if (kidoTorn > 0.001) { left = texture(Sampler0, kidoUV * 0.31).r * 0.8 + 0.35 - kidoTorn; if (left < 0.0) discard; }
#endif
    vec3 eye = normalize(kidoEye), face = normalize(cross(dFdx(kidoEye), dFdy(kidoEye))), whole = normalize(kidoNormal);
    if (dot(face, eye) < 0.0) face = -face;
    if (dot(whole, face) < 0.0) whole = -whole;
    vec3 round = normalize(whole * 0.62 + face * 0.38); // the great forms decide the zones, the cut of each face only bends their border
    float heat = kidoChannels.r * 2.0 - 0.6, light = dot(round, vec3(-0.140, 0.955, -0.221));
    vec4 run = iceNoise(kidoUV.x, kidoUV.y, 0.154);
    vec2 inside = kidoUV * 0.27 + eye.xz * 0.17 + vec2(kidoFlow * 0.011, eye.y * 0.12);
    float near = texture(Sampler0, inside).r, far = texture(Sampler0, inside.yx * 2.1 + eye.zy * 0.24 + 0.37).r, grain = texture(Sampler0, kidoUV * 0.83 + 0.19).r;
    float fine = 1.0 - smoothstep(0.03, 0.14, fwidth(kidoUV.x) + fwidth(kidoUV.y)); // from far away only the two zones are left
    float zone = light * 0.62 + (heat - 0.5) * 0.95 + (run.r - 0.5) * 1.35 + (near - 0.45) * 0.30 * fine - 0.17, soft = max(0.018, fwidth(zone) * 0.7), lit = smoothstep(-soft, soft, zone);
    vec3 dark = mix(vec3(0.016, 0.063, 0.231), vec3(0.039, 0.200, 0.529), smoothstep(-1.05, -0.12, zone));
    dark = mix(dark, vec3(0.094, 0.451, 0.757), 0.80 * smoothstep(0.50, 0.66, far * 0.72 + run.g * 0.28) * smoothstep(-0.95, -0.25, zone)); // patches of light caught inside
    dark = mix(dark, vec3(0.557, 0.863, 0.980), 0.60 * fine * (1.0 - smoothstep(0.0, 0.016, abs(run.g - 0.5)))); // threads
    vec3 pale = mix(vec3(0.243, 0.639, 0.824), vec3(0.620, 0.894, 0.953), smoothstep(0.34, 0.60, mix(0.47, grain * 0.60 + near * 0.40, 0.35 + 0.65 * fine)));
    pale = mix(pale, vec3(0.937, 0.988, 1.0), smoothstep(0.36, 0.44, zone + (grain - 0.45) * 0.55 * fine)); // where it falls full, torn too
    pale = mix(pale, vec3(0.965, 0.996, 1.0), 1.0 - smoothstep(0.030, 0.060, zone)); // the border itself is lit
    vec3 color = mix(dark, pale, lit);
    float side = 1.0 - abs(dot(round, eye)); color = mix(color, mix(vec3(0.286, 0.706, 0.933), vec3(0.941, 0.992, 1.0), lit), 0.80 * smoothstep(0.62, 0.90, side));
    float e = kidoChannels.a;
    if (e > 0.05) { float w = min(e - 0.1, 1.0 - e), thin = fwidth(e); color = mix(color, vec3(0.957, 0.996, 1.0), (0.62 + 0.38 * lit) * (1.0 - smoothstep(0.030, 0.055 + thin * 1.2, w))); } // where it was cut
    color = mix(color, vec3(1.0), kidoChannels.b);
    if (kidoTorn > 0.001) color = mix(vec3(0.949, 0.992, 1.0), color, smoothstep(0.0, 0.07, left));
    fragColor = linear_fog(vec4(color * ColorModulator.rgb, 1.0), kidoDistance, FogStart, FogEnd, FogColor);
}
