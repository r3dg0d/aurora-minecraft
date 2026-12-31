#include "/lib/voxel_core.glsl"
vec3 toVoxel(vec3 player) { return player + fract(cameraPosition) + vec3(VOXELS_SIZE / 2); }
bool inVolume(vec3 v) { return all(greaterThan(v, vec3(1.0))) && all(lessThan(v, vec3(VOXELS_SIZE) - 1.0)); }
float volumeFade(vec3 player) {
    vec3 q = abs(player) / vec3(VOXELS_SIZE / 2);
    return 1.0 - smoothstep(0.75, 0.96, max(q.x, max(q.y, q.z)));
}

#ifdef READ_VOXELS
uniform sampler3D voxelTex, lightTexA, lightTexB;

vec4 floodRaw(vec3 v) {
    vec3 uv = v / vec3(VOXELS_SIZE);
    return frameCounter % 2 == 0 ? texture(lightTexA, uv) : texture(lightTexB, uv);
}

// Colour of block light at a surface. The game's own light level keeps deciding how bright it is.
vec3 lampTint(vec3 player, vec3 normal, vec3 plain) {
    vec3 v = toVoxel(player + normal * 0.5);
    if (!inVolume(v)) return plain;
    vec3 c = floodRaw(v).rgb;
    float l = max(luma(c), 1e-6);
    float known = smoothstep(0.0004, 0.006, l) * volumeFade(player);
    vec3 hue = c / l;
    hue = mix(vec3(1.0), hue, 0.86);
    return mix(plain, hue * luma(plain), known);
}
#endif
