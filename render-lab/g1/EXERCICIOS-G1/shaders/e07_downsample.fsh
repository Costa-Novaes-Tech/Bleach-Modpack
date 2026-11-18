#version 150 core

in vec3 vColor;
in vec2 vUV;

uniform sampler2D uSourceTex;
uniform vec2 uSourceTexelSize;

out vec4 fragColor;

void main() {
    // Passe explicito de downsampling 2x2 (box/bilinear 4-tap nos centros de sub-texel)
    vec2 halfTexel = uSourceTexelSize * 0.5;
    vec3 c0 = texture(uSourceTex, vUV + vec2(-halfTexel.x, -halfTexel.y)).rgb;
    vec3 c1 = texture(uSourceTex, vUV + vec2( halfTexel.x, -halfTexel.y)).rgb;
    vec3 c2 = texture(uSourceTex, vUV + vec2(-halfTexel.x,  halfTexel.y)).rgb;
    vec3 c3 = texture(uSourceTex, vUV + vec2( halfTexel.x,  halfTexel.y)).rgb;
    fragColor = vec4((c0 + c1 + c2 + c3) * 0.25, 1.0);
}
