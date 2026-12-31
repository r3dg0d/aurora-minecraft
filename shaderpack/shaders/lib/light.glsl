// lm.x is block light and lm.y sky light, both 0..1.
vec3 shade(vec3 albedo, vec3 normal, vec2 lm, vec3 player, float foliage, float emission, float jitter) {
    vec3 sun = sunDir(), l = lightDir();
    vec3 torch = vec3(1.0, 0.56, 0.26) * (pow(lm.x, 4.0) * 2.4 + lm.x * lm.x * 0.35);
#if defined NETHER
    vec3 light = torch + toLinear(fogColor) * 0.7 + vec3(0.17, 0.11, 0.09) * (0.8 + 0.2 * normal.y);
#elif defined END
    vec3 light = torch + vec3(0.20, 0.155, 0.27) * (0.75 + 0.25 * normal.y) + vec3(0.13, 0.10, 0.20) * max(dot(normal, normalize(vec3(0.4, 0.8, 0.3))), 0.0);
#else
    float ndl = max(dot(normal, l), 0.0);
    float diffuse = mix(ndl, 0.55 + 0.25 * ndl, foliage);
    vec3 direct = vec3(0.0);
    float open = smoothstep(0.20, 0.75, lm.y);
    if (diffuse * open > 0.0) {
        direct = directLight(sun) * diffuse * open * shadowAt(player, normal, ndl, jitter);
        direct *= 1.0 + foliage * 0.9 * pow(max(dot(normalize(player), l), 0.0), 6.0);
    }
    vec3 bounce = directLight(sun) * vec3(0.55, 0.52, 0.42) * 0.045 * (1.0 - normal.y * 0.6);
    vec3 light = direct + (skyAmbient(sun) * (0.78 + 0.22 * normal.y) + bounce) * lm.y * lm.y + torch + vec3(0.0065, 0.0070, 0.0085);
#endif
    return albedo * (light + emission);
}
