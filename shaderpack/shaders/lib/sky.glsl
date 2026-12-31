float dayAmount(vec3 sun) { return smoothstep(-0.10, 0.22, sun.y); }

// Colour of the direct light: sun while it is up, a faint blue moon otherwise.
vec3 directLight(vec3 sun) {
    vec3 day = mix(vec3(1.0, 0.36, 0.12), vec3(1.0, 0.91, 0.78), smoothstep(0.0, 0.38, sun.y)) * 2.75 * smoothstep(0.0, 0.10, sun.y);
    vec3 night = vec3(0.30, 0.42, 0.75) * 0.13 * smoothstep(0.0, 0.10, -sun.y);
    return (day + night) * (1.0 - rainStrength * 0.85);
}

vec3 skyAmbient(vec3 sun) {
    vec3 c = mix(vec3(0.016, 0.024, 0.052), vec3(0.42, 0.58, 0.88), dayAmount(sun));
    return mix(c, vec3(luma(c)) * 0.75, rainStrength * 0.8);
}

float auroraNight() {
#if AURORA_NIGHTS == 0
    return 0.0;
#else
    float chance = AURORA_NIGHTS == 1 ? 0.22 : AURORA_NIGHTS == 2 ? 0.55 : 1.01;
    float night = float(worldDay) + (worldTime < 6000 ? -1.0 : 0.0);
    return step(hash12(vec2(night, 91.7)), chance) * (0.6 + 0.4 * hash12(vec2(night, 17.3)));
#endif
}

// Long meandering lines seen from below, combed into rays along their length.
float curtains(vec2 p, float a, float t) {
    p += (vec2(noise2(p * 0.45 + vec2(t * 0.012, 3.0)), noise2(p * 0.45 + vec2(8.0, -t * 0.010))) - 0.5) * 1.7;
    float sum = 0.0;
    for (int k = 0; k < 3; k++) {
        float fk = float(k), an = 0.35 + fk * 0.27;
        vec2 q = mat2(cos(an), -sin(an), sin(an), cos(an)) * p;
        float course = (fk - 1.0) * 2.1 + (noise1(q.x * 0.33 + fk * 19.0 + t * 0.006) - 0.5) * 3.0 + 0.10 * sin(q.x * 3.1 + t * 0.16 + fk * 2.0);
        float d = q.y - course;
        float comb = noise1(q.x * 6.5 + t * 0.10 + fk * 31.0) * (0.55 + 0.45 * noise1(q.x * 23.0 - t * 0.31));
        float reach = mix(1.0, smoothstep(0.02, 0.75, comb * 1.35 - a * 0.42), smoothstep(0.0, 0.16, a));
        float extent = smoothstep(0.30, 0.68, noise1(q.x * 0.31 - t * 0.008 + fk * 57.0));
        sum += (exp(-d * d * 190.0) + 0.16 * exp(-abs(d) * 5.5)) * reach * (0.35 + comb) * extent;
    }
    return sum;
}

vec3 aurora(vec3 dir, vec3 sun, int samples, float jitter) {
    float strength = auroraNight() * smoothstep(0.02, 0.20, -sun.y) * (1.0 - rainStrength);
    if (strength <= 0.0 || dir.y < 0.05) return vec3(0.0);
    vec3 sum = vec3(0.0);
    for (int i = 0; i < samples; i++) {
        float a = (float(i) + jitter) / float(samples);
        float density = curtains(dir.xz / dir.y * (1.0 + a * 0.85), a, frameTimeCounter) * exp(-a * 2.6) * smoothstep(0.0, 0.05, a);
        vec3 tint = mix(mix(vec3(0.10, 1.0, 0.42), vec3(0.10, 0.62, 0.90), smoothstep(0.10, 0.45, a)), vec3(0.46, 0.22, 0.95), smoothstep(0.40, 0.90, a));
        sum += tint * density;
    }
    return sum / float(samples) * 3.0 * strength * smoothstep(0.05, 0.22, dir.y);
}

// Sky without the sun disc, stars or auroras: also the colour that distance fades to.
vec3 atmosphere(vec3 dir, vec3 sun) {
    float up = max(dir.y, 0.0), day = dayAmount(sun), toSun = max(dot(dir, sun), 0.0);
    vec3 zenith = mix(vec3(0.0035, 0.0060, 0.0170), vec3(0.085, 0.235, 0.640), day);
    vec3 horizon = mix(vec3(0.011, 0.018, 0.040), vec3(0.480, 0.680, 0.980), day);
    vec3 c = mix(horizon, zenith, 1.0 - exp(-up * 4.2));
    float low = exp(-abs(sun.y + 0.01) * 7.5) * smoothstep(-0.22, 0.02, sun.y);
    c += vec3(1.0, 0.33, 0.10) * low * exp(-up * 6.0) * (0.22 + 1.1 * pow(toSun, 4.0));
    c += vec3(0.42, 0.13, 0.36) * low * exp(-abs(up - 0.22) * 7.0) * 0.24;
    c += vec3(1.0, 0.82, 0.58) * (pow(toSun, 64.0) * 0.35 + pow(toSun, 8.0) * 0.10) * day;
    return mix(c, vec3(luma(c)) * vec3(0.60, 0.64, 0.70), rainStrength * 0.85);
}

float cloudDensity(vec2 p) {
    float n = noise2(p) * 0.55 + noise2(p * 2.1 + 5.0) * 0.27 + noise2(p * 4.3 - 9.0) * 0.12 + noise2(p * 8.9) * 0.06;
    return smoothstep(mix(0.54, 0.34, rainStrength), 0.80, n);
}

vec4 clouds(vec3 dir, vec3 sun) {
#ifdef CLOUDS
    if (dir.y < 0.03) return vec4(0.0);
    vec2 p = (dir.xz / dir.y * 260.0 + cameraPosition.xz) * 0.0032 + frameTimeCounter * vec2(0.0045, 0.0017);
    float d = cloudDensity(p);
    if (d <= 0.0) return vec4(0.0);
    vec3 l = sun.y > 0.0 ? sun : -sun;
    float shade = exp(-cloudDensity(p + l.xz * 0.22) * 1.6);
    vec3 lit = directLight(sun) * 0.34 * shade * (1.0 + 1.4 * pow(max(dot(dir, l), 0.0), 12.0)) + skyAmbient(sun) * 0.62;
    return vec4(lit, d * 0.88 * smoothstep(0.03, 0.18, dir.y));
#else
    return vec4(0.0);
#endif
}

vec3 stars(vec3 dir, vec3 sun) {
    float night = smoothstep(0.02, 0.22, -sun.y) * (1.0 - rainStrength);
    if (night <= 0.0 || dir.y < 0.0) return vec3(0.0);
    vec3 a = abs(dir);
    vec2 uv = a.y > a.x && a.y > a.z ? dir.xz / a.y : a.x > a.z ? dir.zy / a.x + 7.0 : dir.xy / a.z + 13.0;
    uv *= 95.0;
    float seed = hash12(floor(uv));
    float star = step(0.989, seed) * (0.12 + 0.88 * pow(fract(seed * 613.0), 3.0)) * exp(-dot(fract(uv) - 0.5, fract(uv) - 0.5) * 34.0);
    float twinkle = 0.75 + 0.25 * sin(frameTimeCounter * (1.0 + seed * 3.0) + seed * 400.0);
    return mix(vec3(0.75, 0.85, 1.0), vec3(1.0, 0.88, 0.72), fract(seed * 91.0)) * star * twinkle * night * 0.75 * smoothstep(0.0, 0.18, dir.y);
}

#if defined NETHER
vec3 fullSky(vec3 dir, vec3 sun, int samples, float jitter) { return mix(toLinear(fogColor), vec3(luma(toLinear(fogColor))), 0.25) * 1.2; }
#elif defined END
vec3 fullSky(vec3 dir, vec3 sun, int samples, float jitter) {
    vec2 p = dir.xz / (0.4 + abs(dir.y));
    float n = noise2(p * 1.6 + frameTimeCounter * 0.004) * noise2(p * 3.7 - 4.0);
    vec3 c = mix(vec3(0.008, 0.006, 0.016), vec3(0.052, 0.024, 0.088), n * 1.5);
    vec2 uv = p * 70.0;
    float seed = hash12(floor(uv));
    return c + vec3(0.7, 0.6, 1.0) * step(0.982, seed) * exp(-dot(fract(uv) - 0.5, fract(uv) - 0.5) * 30.0) * 0.5;
}
#else
vec3 fullSky(vec3 dir, vec3 sun, int samples, float jitter) {
    vec3 c = atmosphere(dir, sun) + stars(dir, sun);
#if AURORA_NIGHTS > 0
    c += aurora(dir, sun, samples, jitter);
#endif
    float clear = 1.0 - rainStrength;
    c += vec3(1.0, 0.86, 0.64) * smoothstep(0.99930, 0.99955, dot(dir, sun)) * 26.0 * clear * smoothstep(-0.03, 0.0, dir.y);
    float moon = smoothstep(0.99945, 0.99965, dot(dir, -sun));
    c += vec3(0.72, 0.80, 1.0) * moon * (0.55 + 0.45 * noise2(dir.xy * 160.0)) * 1.1 * clear * smoothstep(-0.03, 0.0, dir.y);
    vec4 cl = clouds(dir, sun);
    return mix(c, cl.rgb, cl.a);
}
#endif
