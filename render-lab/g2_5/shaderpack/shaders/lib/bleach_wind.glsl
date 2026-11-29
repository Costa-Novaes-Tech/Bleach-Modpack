// Shared Bleach G3-Proto v7 Organic Directional Wind & Traveling Gust Model (GLSL 120)
// Keeps foliage, grass, crops, water waves and rain slant moving in one coherent wind direction
// with realistic calm lulls and rolling gust fronts.

vec2 bleachWindDir(float t) {
    float angle = 0.65 + 0.55 * sin(t * 0.018) + 0.30 * cos(t * 0.0073);
    return vec2(cos(angle), sin(angle));
}

float bleachGlobalGust(float t, float rain, float thunder) {
    // Organic non-periodic swell: quiet lulls punctuated by sweeping wind gusts
    float w1 = 0.5 + 0.5 * sin(t * 0.24 + sin(t * 0.09) * 1.4);
    float w2 = 0.5 + 0.5 * sin(t * 0.53 - 1.2);
    float gustPeak = pow(clamp(w1 * 0.68 + w2 * 0.32, 0.0, 1.0), 2.1);
    float base = 0.22 + rain * 0.48 + thunder * 0.45;
    float gustAmp = 0.68 + rain * 0.75 + thunder * 0.65;
    return base + gustPeak * gustAmp;
}

float bleachLocalGustFront(vec3 wp, vec2 dir, float t, float rain, float thunder) {
    // Traveling gust bands sweeping across the terrain along windDir
    float along = dot(wp.xz, dir);
    float crossPos = dot(wp.xz, vec2(-dir.y, dir.x));
    float speed = 3.2 + rain * 2.4 + thunder * 2.0;
    float front1 = 0.5 + 0.5 * sin(along * 0.16 - t * speed + sin(crossPos * 0.09) * 1.6);
    float front2 = 0.5 + 0.5 * sin(along * 0.34 - t * (speed * 1.45) + crossPos * 0.14);
    float band = pow(front1, 2.2) * 0.72 + front2 * 0.28;
    return bleachGlobalGust(t, rain, thunder) * (0.42 + 0.85 * band);
}
