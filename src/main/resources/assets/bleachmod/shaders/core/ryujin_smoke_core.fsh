#version 150
in vec4 vertexColor;
out vec4 fragColor;
void main() {
    // Only the dense interior owns depth. Wispy edges remain in the color-only pass.
    if(vertexColor.a < .72) discard;
    fragColor=vec4(vertexColor.rgb,1.0);
}
