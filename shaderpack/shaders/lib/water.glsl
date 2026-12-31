// Slope of four travelling wave fields. Fine ones fade with distance instead of turning into noise.
vec2 waveSlope(vec2 p, float dist) {
    float t = frameTimeCounter * WAVE_SPEED;
    vec2 slope = vec2(0.0);
    vec2 q = p + (vec2(noise2(p * 0.11 + t * 0.05), noise2(p * 0.11 + 40.0 - t * 0.04)) - 0.5) * 2.5;
    for (int i = 0; i < 5; i++) {
        float scale = 0.17 * exp2(float(i) * 1.22), seen = 1.0 - smoothstep(50.0, 190.0, dist * scale);
        if (seen <= 0.0) break;
        float an = 0.45 + float(i) * 2.1, c = cos(an), s = sin(an);
        mat2 turn = mat2(c, s, -s, c);
        vec2 k = turn * q * scale * vec2(1.0, 0.62) + vec2(t * (0.30 + 0.26 * float(i)), float(i) * 13.0);
        slope += (noiseSlope(k).yz * vec2(1.0, 0.62)) * turn * 0.115 * (1.0 - 0.09 * float(i)) * seen;
    }
    return slope;
}

// Rings of raindrops: every cell gets one drop at its own moment.
vec2 rainSlope(vec2 p) {
    vec2 sum = vec2(0.0);
    for (int i = 0; i < 2; i++) {
        vec2 q = p * (1.6 + float(i) * 0.9) + float(i) * 17.3, cell = floor(q);
        float seed = hash12(cell), time = frameTimeCounter * 1.3 + seed * 9.0;
        vec2 at = fract(q) - 0.5 - (vec2(hash12(cell + floor(time) * 1.7), hash12(cell + 5.0 + floor(time) * 2.3)) - 0.5) * 0.5;
        float age = fract(time), r = length(at);
        float ring = sin((r - age * 0.45) * 60.0) * smoothstep(0.09, 0.0, abs(r - age * 0.45)) * (1.0 - age) * smoothstep(0.5, 0.4, r);
        sum += at / max(r, 0.01) * ring;
    }
    return sum;
}

// Light gathered by the surface into moving, branching lines.
float caustics(vec2 p) {
    float t = frameTimeCounter * WAVE_SPEED * 0.55;
    vec2 q = p * 0.62 + (vec2(noise2(p * 0.5 + t), noise2(p * 0.5 - t + 21.0)) - 0.5) * 1.5;
    float a = 1.0 - abs(noise2(q * 1.25 + t * vec2(0.6, 0.25)) * 2.0 - 1.0), b = 1.0 - abs(noise2(q * 1.55 - t * vec2(0.3, 0.55) + 9.0) * 2.0 - 1.0);
    return pow(min(a, b) * 0.6 + a * b * 0.4, 5.0);
}
