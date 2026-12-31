// Volumetric clouds: billowing cumulus between two heights, marched against the scene and lit by the sun or moon.
const float CLOUD_BASE = 236.0, CLOUD_TOP = 342.0;

vec3 cloudWind() { return vec3(1.0, 0.0, 0.35) * frameTimeCounter * 1.5; }

float cloudCover(vec2 xz) {
    vec2 p = (xz + cloudWind().xz) * 0.00125;
    float big = noise2(p) * 0.62 + noise2(p * 2.7 + 11.0) * 0.38;
    float amount = mix(0.56 - 0.13 * (CLOUD_COVER - 1.0) * 2.5, 0.22, rainStrength);
    return smoothstep(amount, amount + 0.30, big);
}

float cloudDensity(vec3 p, bool fine) {
    float h = (p.y - CLOUD_BASE) / (CLOUD_TOP - CLOUD_BASE);
    if (h <= 0.0 || h >= 1.0) return 0.0;
    float cover = cloudCover(p.xz);
    // Flat bases, domed tops; taller where cover is thick.
    float shape = cover * smoothstep(0.0, 0.10, h) - sq(h) * mix(1.15, 0.45, rainStrength);
    if (shape <= 0.0) return 0.0;
    vec3 q = (p + cloudWind()) * 0.021;
    float n = noise3(q) * 0.60 + noise3(q * 2.6 + vec3(0.0, frameTimeCounter * 0.02, 0.0)) * 0.28;
    n += fine ? noise3(q * 6.7) * 0.12 : 0.06;
    return clamp((shape * 1.45 - (1.0 - n) * 0.95) * 2.6, 0.0, 1.0);
}

// How much direct light passes the layer above a point (relative to the world).
float cloudShadow(vec3 world, vec3 l) {
#if CLOUD_STEPS > 0
    if (l.y < 0.03 || world.y > CLOUD_BASE + 20.0) return 1.0;
    vec3 p = world + l * (CLOUD_BASE + 26.0 - world.y) / max(l.y, 0.12);
    float d = cloudDensity(p, false) + cloudDensity(p + vec3(0.0, 22.0, 0.0), false);
    return mix(exp(-d * 1.7), 1.0, 0.18 + 0.5 * rainStrength);
#else
    return 1.0;
#endif
}

// rgb: light scattered towards the camera, a: how much of what lies behind still shows.
vec4 marchClouds(vec3 dir, vec3 sun, float limit, int steps, float jitter) {
    float height = cameraPosition.y;
    if (abs(dir.y) < 0.004) dir.y = 0.004;
    vec2 span = layerSpan(height, dir.y, CLOUD_BASE, CLOUD_TOP);
    span.y = min(span.y, min(limit, 7000.0));
    if (span.x >= span.y) return vec4(0.0, 0.0, 0.0, 1.0);
    span.y = min(span.y, span.x + 900.0);
    vec3 l = sun.y > -0.02 ? sun : -sun;
    float stride = (span.y - span.x) / float(steps), cs = dot(dir, l);
    float phase = mix(0.35 / pow(max(1.36 - 1.2 * cs, 0.05), 1.5), 0.30, 0.45) + 0.12;
    vec3 direct = directLight() * (1.0 + 0.6 * step(sun.y, 0.0)), ambient = skyAmbient() + auroraGlow() * 1.5;
    float bolt = lightningBoltPosition.w;
    vec3 sum = vec3(0.0);
    float through = 1.0, where = 0.0, weight = 0.0;
    for (int i = 0; i < steps; i++) {
        float t = span.x + (float(i) + jitter) * stride;
        vec3 p = cameraPosition + dir * t;
        float d = cloudDensity(p, true);
        if (d <= 0.002) continue;
        float depth = 0.0;
        for (int k = 1; k <= 3; k++) depth += cloudDensity(p + l * float(k * k) * 5.5, false) * float(k);
        float h = (p.y - CLOUD_BASE) / (CLOUD_TOP - CLOUD_BASE);
        // Two octaves of extinction stand in for light scattered more than once.
        float lit = exp(-depth * 1.15) + 0.34 * exp(-depth * 0.30);
        lit = mix(lit, 0.45, 0.85 * rainStrength); // no silver edges under an overcast sky
        float powder = 1.0 - 0.55 * exp(-d * 5.0);
        vec3 c = direct * lit * phase * powder * 1.15 + ambient * (0.34 + 0.50 * h) + vec3(0.7, 0.8, 1.0) * bolt * 1.5 * exp(-sq(length(p.xz - cameraPosition.xz - lightningBoltPosition.xz) * 0.004));
        float a = 1.0 - exp(-d * stride * 0.050);
        sum += c * a * through;
        where += t * a * through;
        weight += a * through;
        through *= 1.0 - a;
        if (through < 0.02) break;
    }
    if (weight > 0.0) { // distance turns clouds into air
        float haze = 1.0 - exp(-where / weight * 0.00042 * (1.0 + 1.5 * rainStrength));
        sum = mix(sum, atmosphere(normalize(vec3(dir.x, max(dir.y, 0.03), dir.z)), sun) * (1.0 - through), haze);
    }
    float fade = smoothstep(7000.0, 3800.0, span.x);
    return vec4(sum * fade, mix(1.0, through, fade));
}
