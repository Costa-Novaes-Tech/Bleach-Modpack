#version 120

varying vec4 glcolor;
varying vec3 worldPos;
varying float viewDist;

float hash31(vec3 p) {
    vec3 q = fract(p * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

void main() {
    vec3 col = glcolor.rgb;
    float luma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    float warmness = clamp((col.r - col.b) * 1.8, 0.0, 1.0);

    // Subtle 1-block & half-block Minecraft procedural micro-grain strictly on distant Horizon LOD (72m..265m)
    float lodMask = smoothstep(72.0, 96.0, viewDist) * (1.0 - smoothstep(190.0, 265.0, viewDist));
    if (lodMask > 0.01) {
        // Keep distant water glassy & smooth and glowing night lights clean while texturing terrain & canopies
        float waterQuiet = 1.0 - smoothstep(0.05, 0.16, col.b - col.g);
        float lightQuiet = 1.0 - smoothstep(0.68, 0.86, luma);
        float g1 = hash31(floor(worldPos + 0.002));
        float g2 = hash31(floor(worldPos * 2.0 + 0.002));
        float grain = ((g1 - 0.5) * 0.12 + (g2 - 0.5) * 0.06) * lodMask * waterQuiet * lightQuiet;
        col = clamp(col * (1.0 + grain), 0.0, 1.0);
    }

    float lumaPost = dot(col, vec3(0.2126, 0.7152, 0.0722));
    // Warm amber/gold distant lights (LOD village lanterns/torches/lava & fire VFX) bloom cleanly without blooming snow!
    float bloomThresh = mix(0.78, 0.64, warmness);
    vec3 emissive = col * smoothstep(bloomThresh, 1.0, lumaPost) * mix(0.45, 0.82, warmness) * glcolor.a;

    /* DRAWBUFFERS:01 */
    gl_FragData[0] = vec4(col, glcolor.a);
    gl_FragData[1] = vec4(emissive, glcolor.a);
}
