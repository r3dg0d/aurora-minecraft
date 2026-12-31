// The world around the camera as a grid of 192 x 96 x 192 cells, refilled every frame by the shadow pass.
// Alpha is the kind of cell: 0 empty, 1 opaque, 0.9 tinted glass, otherwise (id - 10050 + 10) / 255 for lamps.
const ivec3 VOXELS_SIZE = ivec3(192, 96, 192);

int lampOf(float a) { int i = int(a * 255.0 + 0.5); return i >= 10 && i < 60 ? i - 10 : -1; }

vec3 lampColor(int id) {
    if (id == 0) return vec3(1.00, 0.38, 0.09) * 1.3;   // lava
    if (id == 1) return vec3(1.00, 0.66, 0.30) * 1.2;   // glowstone
    if (id == 2) return vec3(0.52, 0.88, 1.00) * 1.1;   // sea lantern
    if (id == 3) return vec3(1.00, 0.52, 0.24);         // shroomlight
    if (id == 4) return vec3(1.00, 0.55, 0.18);         // jack o'lantern
    if (id == 5) return vec3(1.00, 0.60, 0.30) * 1.1;   // redstone lamp
    if (id == 6) return vec3(1.00, 0.78, 0.34);         // ochre froglight
    if (id == 7) return vec3(0.50, 1.00, 0.48);         // verdant froglight
    if (id == 8) return vec3(0.96, 0.50, 0.98);         // pearlescent froglight
    if (id == 9) return vec3(0.68, 0.90, 1.00) * 1.3;   // beacon
    if (id == 10) return vec3(1.00, 0.32, 0.08) * 0.35; // magma
    if (id == 11) return vec3(0.58, 0.18, 1.00) * 0.7;  // crying obsidian
    if (id == 12) return vec3(0.66, 0.26, 1.00) * 0.9;  // respawn anchor
    if (id == 13) return vec3(1.00, 0.50, 0.18) * 0.7;  // lit furnaces
    if (id == 14) return vec3(0.16, 0.70, 0.86) * 0.4;  // sculk
    if (id == 15) return vec3(1.00, 0.66, 0.36);        // copper bulb
    if (id == 20) return vec3(1.00, 0.56, 0.22);        // torch
    if (id == 21) return vec3(0.22, 0.74, 1.00) * 0.8;  // soul light
    if (id == 22) return vec3(1.00, 0.16, 0.08) * 0.55; // redstone torch
    if (id == 23) return vec3(1.00, 0.60, 0.26) * 1.1;  // lantern
    if (id == 24) return vec3(0.92, 0.90, 1.00);        // end rod
    if (id == 25) return vec3(1.00, 0.46, 0.14) * 1.1;  // fire
    if (id == 26) return vec3(0.68, 0.40, 1.00) * 0.4;  // amethyst
    if (id == 27) return vec3(0.50, 0.86, 0.66) * 0.4;  // glow lichen
    if (id == 28) return vec3(1.00, 0.66, 0.22) * 0.9;  // glow berries
    if (id == 29) return vec3(1.00, 0.62, 0.30) * 0.8;  // candles
    if (id == 30) return vec3(0.52, 0.18, 1.00) * 0.9;  // nether portal
    if (id == 31) return vec3(0.40, 1.00, 0.52) * 0.8;  // copper torch and lantern
    if (id == 32) return vec3(0.60, 0.30, 0.95) * 0.4;  // enchanting table
    if (id == 33) return vec3(0.60, 0.95, 0.75) * 0.5;  // sea pickle
    return vec3(1.0, 0.6, 0.3);
}
