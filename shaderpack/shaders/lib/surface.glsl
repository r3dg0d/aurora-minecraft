#include "/lib/water.glsl"
// Rain: open ground darkens, smooths out and collects water in low spots.
void soak(inout vec3 albedo, inout vec3 n, inout float smoothness, vec3 face, vec3 player, float sky, float sss) {
#if defined PUDDLES && defined OVERWORLD
    float wet = wetness * smoothstep(0.86, 0.97, sky) * (1.0 - snowyAir);
    if (wet < 0.01) return;
    vec3 w = player + cameraPosition;
    float up = smoothstep(0.3, 0.9, face.y);
    float pool = smoothstep(0.46, 0.62, noise2(w.xz * 0.21) * 0.62 + noise2(w.xz * 0.83 + 7.0) * 0.38) * up * smoothstep(0.35, 0.9, wet) * (1.0 - sss);
    albedo *= mix(1.0, 0.62, wet * (0.45 + 0.55 * up) * (1.0 - 0.6 * sss));
    smoothness = mix(smoothness, max(smoothness, 0.52), wet * up * (1.0 - 0.7 * sss));
    smoothness = mix(smoothness, 0.97, pool);
    vec2 rings = rainStrength > 0.05 && dot(player, player) < 1200.0 ? rainSlope(w.xz) * 0.10 * rainStrength : vec2(0.0);
    n = normalize(mix(n, vec3(rings.x, 1.0, rings.y), pool));
#endif
}
