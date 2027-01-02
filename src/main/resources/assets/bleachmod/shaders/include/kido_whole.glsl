#version 150
// Ice without a hole anywhere, for two programs: kido_whole, and kido_whole_lit, which also tells its light.
#moj_import <fog.glsl>
uniform sampler2D Sampler0; // tear, brush, flow: here the cracks and stains inside the crystal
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
in float kidoVeil;       // seen through, dot by dot of the screen: what stands between the camera and whom he looks at
flat in int kidoKind;    // 0 any solid, 1 bar, 2 slab, 3 outline, 4 halo, 5 flat halo, 6 pen, 7 steel, 8 spindle, 9 halo of bar and spindle, 10 ball: a bar seen from its point, 11 dust, a soft veil, 12 spark, hot metal, 13 thick ice
flat in int kidoPalette; // 0 steel, 1 red, 2 yellow, 3 rose; 4 more: the frame of the blow, white and ink
flat in int kidoTint;    // white steel in other colours: 1 frost and cold air, 2 frost on the ground, 3 lacquered wood, 4 thick ice, 5 a dry brush on paper, 6 earth, 7 a bit of the floor, 8 the reiatsu of Zaraki, 9 the flowers of the Bankai of Hyorinmaru, 10 the blades of its wings, 11 the dragon of its Shikai
flat in vec3 kidoGround;
// Drawn once, it may also say apart how much of it is light: see client.light.OwnLight. In place of ColorModulator, the light has a tint of its own.
#ifdef KIDO_LIT
layout(location = 0) out vec4 fragColor;
layout(location = 1) out vec4 lightColor;
uniform vec4 LightTint;
#define SHINES(what) lightColor = what
#else
out vec4 fragColor;
#define SHINES(what)
#endif

#moj_import <bleachmod:kido_ice.glsl>

// Ice without a hole anywhere: see kido_ice.glsl.
void main() { if (kidoTint == 10) crystal(); else if (kidoTint == 11) wyrm(); else thickIce(); }
