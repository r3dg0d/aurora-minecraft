// Shared value noise. Needs aurora:sdf.glsl for aurora_hash.
float aurora_noise1(float x) {
    float i = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(aurora_hash(vec2(i, 7.0)), aurora_hash(vec2(i + 1.0, 7.0)), f);
}

float aurora_noise2(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(aurora_hash(i), aurora_hash(i + vec2(1, 0)), f.x), mix(aurora_hash(i + vec2(0, 1)), aurora_hash(i + vec2(1, 1)), f.x), f.y);
}

float aurora_fbm2(vec2 p) {
    return aurora_noise2(p) * 0.52 + aurora_noise2(p * 2.03 + 17.0) * 0.26 + aurora_noise2(p * 4.1 - 9.0) * 0.13 + aurora_noise2(p * 8.3 + 31.0) * 0.09;
}
