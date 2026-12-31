// The atmosphere is integrated once per frame into a small map (colortex12); everything else looks it up.
// Row 0 of that map holds the colours of the direct light, the sky's ambient light and the aurora's glow.
#ifndef BUILD_ATMOSPHERE
uniform sampler2D colortex12;
vec3 directLight() { return texelFetch(colortex12, ivec2(0, 0), 0).rgb; }
vec3 skyAmbient() { return texelFetch(colortex12, ivec2(1, 0), 0).rgb; }
vec3 auroraGlow() { return texelFetch(colortex12, ivec2(2, 0), 0).rgb; }
#endif
float dayAmount(vec3 sun) { return smoothstep(-0.10, 0.22, sun.y); }

const vec2 SKY_MAP = vec2(256.0, 128.0);

vec2 skyMapUv(vec3 dir, vec3 sun) {
    float az = acos(clamp(dot(normalize(dir.xz + 1e-5), normalize(sun.xz + 1e-5)), -1.0, 1.0)) / PI;
    float el = sign(dir.y) * sqrt(abs(asin(clamp(dir.y, -1.0, 1.0))) / (PI * 0.5));
    return (vec2(az, el * 0.5 + 0.5) * (SKY_MAP - vec2(1.0, 5.0)) + vec2(0.5, 4.5)) / SKY_MAP;
}

#ifndef BUILD_ATMOSPHERE
vec3 atmosphere(vec3 dir, vec3 sun) { return textureLod(colortex12, skyMapUv(dir, sun), 0.0).rgb; }
#endif

float auroraNight() {
#if AURORA_NIGHTS == 0
    return 0.0;
#else
    float chance = AURORA_NIGHTS == 1 ? 0.22 : AURORA_NIGHTS == 2 ? 0.55 : 1.01;
    float night = float(worldDay) + (worldTime < 6000 ? -1.0 : 0.0);
    return step(hash12(vec2(night, 91.7)), chance) * (0.6 + 0.4 * hash12(vec2(night, 17.3)));
#endif
}
float auroraStrength(vec3 sun) { return auroraNight() * smoothstep(0.04, 0.22, -sun.y) * (1.0 - rainStrength); }

// Curtains hang from long meandering lines. Each is a soft body with a bright hem, combed into rays along its length.
float curtains(vec2 p, float a, float t) {
    p += (vec2(noise2(p * 0.45 + vec2(t * 0.012, 3.0)), noise2(p * 0.45 + vec2(8.0, -t * 0.010))) - 0.5) * 1.9;
    float sum = 0.0;
    for (int k = 0; k < 4; k++) {
        float fk = float(k), an = 0.30 + fk * 0.23;
        vec2 q = mat2(cos(an), -sin(an), sin(an), cos(an)) * p;
        float course = (fk - 1.5) * 1.9 + (noise1(q.x * 0.33 + fk * 19.0 + t * 0.007) - 0.5) * 3.2 + (noise1(q.x * 1.3 - t * 0.03 + fk * 7.0) - 0.5) * 0.55 + 0.06 * sin(q.x * 3.1 + t * 0.2 + fk * 2.0);
        float d = q.y - course;
        if (abs(d) > 1.1) continue;
        float fine = noise1(q.x * 21.0 - t * 0.35 + fk * 5.0), broad = noise1(q.x * 5.5 + t * 0.12 + fk * 31.0);
        float comb = broad * (0.45 + 0.75 * fine);
        float reach = mix(1.0, smoothstep(0.0, 0.7, comb * 1.5 - a * 0.55), smoothstep(0.0, 0.12, a));
        float extent = smoothstep(0.28, 0.66, noise1(q.x * 0.29 - t * 0.009 + fk * 57.0));
        // Slowly travelling surges of brightness.
        float surge = 0.7 + 0.6 * smoothstep(0.45, 0.85, noise1(q.x * 0.7 - t * 0.22 + fk * 11.0));
        sum += (exp(-d * d * 260.0) + 0.15 * exp(-abs(d) * 5.0)) * reach * (0.30 + 1.1 * comb) * extent * surge;
    }
    return sum;
}

vec3 aurora(vec3 dir, vec3 sun, int samples, float jitter) {
    float strength = auroraStrength(sun);
    if (strength <= 0.0 || dir.y < 0.04) return vec3(0.0);
    vec3 sum = vec3(0.0);
    vec2 ground = dir.xz / (dir.y + 0.10) * 1.25;
    for (int i = 0; i < samples; i++) {
        float a = (float(i) + jitter) / float(samples);
        a *= a * 0.4 + 0.6; // more samples near the hem
        float weight = exp(-a * 2.7) * smoothstep(0.0, 0.03, a);
        float density = curtains(ground * (1.0 + a * 0.80), a, frameTimeCounter) * weight * (0.6 + 0.8 * a);
        vec3 tint = mix(vec3(0.05, 1.00, 0.36), vec3(0.04, 0.78, 0.74), smoothstep(0.06, 0.30, a));
        tint = mix(tint, vec3(0.16, 0.30, 1.00), smoothstep(0.26, 0.55, a));
        tint = mix(tint, vec3(0.58, 0.16, 0.95), smoothstep(0.50, 0.90, a));
        sum += tint * density;
    }
    // Magenta fringe under the brightest hems.
    return sum / float(samples) * 3.6 * strength * smoothstep(0.04, 0.24, dir.y);
}

vec3 stars(vec3 dir, vec3 sun) {
    float night = smoothstep(0.02, 0.22, -sun.y) * (1.0 - rainStrength);
    if (night <= 0.0 || dir.y < 0.0) return vec3(0.0);
    // The sky turns with the sun.
    float spin = atan(sun.x, sun.y);
    vec3 d = vec3(dir.x * cos(spin) - dir.y * sin(spin), dir.x * sin(spin) + dir.y * cos(spin), dir.z);
    vec3 a = abs(d), sum = vec3(0.0);
    vec2 face = a.y > a.x && a.y > a.z ? d.xz / a.y : a.x > a.z ? d.zy / a.x + 7.0 : d.xy / a.z + 13.0;
    for (int i = 0; i < 2; i++) {
        vec2 uv = face * (i == 0 ? 70.0 : 170.0) + float(i) * 31.0;
        float seed = hash12(floor(uv));
        vec2 off = fract(uv) - 0.5 - (vec2(hash12(floor(uv) + 3.1), hash12(floor(uv) + 8.7)) - 0.5) * 0.6;
        float size = i == 0 ? 60.0 : 28.0;
        float star = step(i == 0 ? 0.985 : 0.975, seed) * (0.15 + 0.85 * pow(fract(seed * 613.0), 4.0)) * exp(-dot(off, off) * size);
        float twinkle = 0.75 + 0.25 * sin(frameTimeCounter * (1.0 + seed * 3.0) + seed * 400.0);
        sum += mix(vec3(0.62, 0.78, 1.0), vec3(1.0, 0.82, 0.62), sq(fract(seed * 91.0))) * star * twinkle * (i == 0 ? 1.5 : 0.5);
    }
    // A faint band of unresolved stars with dust lanes.
    float band = exp(-sq(dot(d, normalize(vec3(0.35, 0.55, 0.75)))) * 14.0);
    float dust = noise3(d * 5.0 + 20.0) * 0.6 + noise3(d * 13.0) * 0.4;
    sum += mix(vec3(0.020, 0.022, 0.040), vec3(0.040, 0.030, 0.042), dust) * band * smoothstep(0.25, 0.8, dust);
    return sum * night * smoothstep(0.0, 0.20, dir.y);
}

#if defined NETHER
vec3 netherAir() { vec3 f = toLinear(fogColor); return mix(f, vec3(luma(f)), 0.2) * 1.3 + vec3(0.012, 0.004, 0.002); }
vec3 fullSky(vec3 dir, vec3 sun, int samples, float jitter) { return netherAir(); }
#elif defined END
uniform float endFlashIntensity;
uniform vec3 endFlashPosition;
// Violet nebulae, thin filaments and a dense star field over the void.
vec3 fullSky(vec3 dir, vec3 sun, int samples, float jitter) {
    float t = frameTimeCounter * 0.006;
    vec3 q = dir * 2.2 + vec3(t, 0.0, -t);
    float warp = noise3(q * 1.3 + 9.0);
    float n = noise3(q + warp * 1.4) * 0.6 + noise3(q * 2.3 + warp) * 0.28 + noise3(q * 5.1) * 0.12;
    float veins = pow(1.0 - abs(noise3(q * 1.7 + warp * 2.0) * 2.0 - 1.0), 4.0);
    vec3 c = mix(vec3(0.006, 0.004, 0.014), vec3(0.070, 0.026, 0.125), smoothstep(0.35, 0.80, n));
    c += vec3(0.035, 0.085, 0.110) * veins * smoothstep(0.30, 0.7, n) * 0.55;
    c += vec3(0.10, 0.03, 0.09) * smoothstep(0.55, 0.9, n) * 0.6;
    vec3 a = abs(dir);
    vec2 uv = (a.y > a.x && a.y > a.z ? dir.xz / a.y : a.x > a.z ? dir.zy / a.x + 7.0 : dir.xy / a.z + 13.0) * 110.0;
    float seed = hash12(floor(uv));
    c += mix(vec3(0.7, 0.6, 1.0), vec3(0.6, 1.0, 0.95), fract(seed * 77.0)) * step(0.978, seed) * exp(-dot(fract(uv) - 0.5, fract(uv) - 0.5) * 34.0) * (0.2 + 0.9 * fract(seed * 311.0));
    vec3 f = normalize(mat3(gbufferModelViewInverse) * endFlashPosition + 1e-5);
    c += vec3(0.40, 0.24, 0.62) * endFlashIntensity * (0.05 + 0.6 * pow(max(dot(dir, f), 0.0), 12.0));
    return c * mix(0.45, 1.0, smoothstep(-0.5, 0.1, dir.y));
}
#else
// Everything beyond the clouds.
vec3 fullSky(vec3 dir, vec3 sun, int samples, float jitter) {
    vec3 c = atmosphere(dir, sun) + stars(dir, sun);
#if AURORA_NIGHTS > 0
    c += aurora(dir, sun, samples, jitter);
#endif
    float clear = 1.0 - rainStrength, low = smoothstep(-0.03, 0.0, dir.y);
    vec3 glare = directLight() / max(luma(directLight()), 1e-4);
    float cs = dot(dir, sun);
    c += glare * (smoothstep(0.99925, 0.99955, cs) * 24.0 + pow(max(cs, 0.0), 900.0) * 1.1) * clear * low * step(0.0, sun.y + 0.06);
    // Moon: a lit disc with maria and a soft halo.
    float cm = dot(dir, -sun);
    if (cm > 0.99 && sun.y < 0.1) {
        vec3 px = normalize(cross(-sun, vec3(0.0, 0.0, 1.0))), py = cross(px, -sun);
        vec2 m = vec2(dot(dir, px), dot(dir, py)) / 0.034;
        float r = dot(m, m), maria = noise2(m * 1.7 + 4.0) * 0.6 + noise2(m * 4.3) * 0.4;
        c += vec3(0.80, 0.88, 1.0) * (smoothstep(1.0, 0.92, r) * mix(0.50, 1.35, smoothstep(0.30, 0.62, maria)) * sqrt(max(1.0 - r * 0.55, 0.0)) + exp(-r * 0.35) * 0.05) * clear * low;
    }
    return c;
}
#endif
