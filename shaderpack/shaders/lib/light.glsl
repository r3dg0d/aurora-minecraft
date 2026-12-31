const vec3 WARM = vec3(1.0, 0.60, 0.31);

// Vanilla light level to brightness: a long, soft falloff with a hot core.
float lampCurve(float l) { return pow(l, 5.0) * 2.5 + l * l * 0.42; }

uniform int heldBlockLightValue, heldBlockLightValue2;

vec3 lampLight(vec3 player, vec3 normal, float level) {
    vec3 tint = WARM;
#if defined VOXELS && defined READ_VOXELS
    tint = lampTint(player, normal, WARM);
#endif
    // A torch in the hand lights the way.
    float held = max(float(max(heldBlockLightValue, heldBlockLightValue2)) - length(player), 0.0) / 15.0;
    return tint * lampCurve(level) + WARM * lampCurve(held) * (1.0 - level * 0.7);
}

// Light arriving from no particular direction.
vec3 ambientLight(vec3 normal, vec2 lm) {
#if defined NETHER
    return netherAir() * 0.9 + vec3(0.30, 0.20, 0.165) * (0.75 + 0.25 * normal.y);
#elif defined END
    return vec3(0.185, 0.150, 0.270) * (0.72 + 0.28 * normal.y) + vec3(0.07, 0.10, 0.14) * max(dot(normal, normalize(vec3(0.4, 0.5, -0.6))), 0.0) + vec3(0.40, 0.26, 0.60) * endFlashIntensity * 0.35;
#else
    vec3 glow = auroraGlow() * (0.6 + 0.4 * normal.y);
    vec3 bounce = directLight() * vec3(0.55, 0.52, 0.42) * 0.050 * (1.0 - normal.y * 0.6);
    return (skyAmbient() * (0.74 + 0.26 * normal.y) + bounce + glow) * lm.y * lm.y + vec3(0.0130, 0.0142, 0.0175);
#endif
}

#ifdef END
vec3 directLightEnd(vec3 normal) { return vec3(0.26, 0.20, 0.38) * max(dot(normal, normalize(vec3(0.4, 0.8, 0.3))), 0.0); }
#endif

// GGX highlight of the sun or moon.
float highlight(vec3 n, vec3 v, vec3 l, float roughness) {
    vec3 h = normalize(v + l);
    float a = max(roughness * roughness, 0.004), a2 = a * a;
    float nh = max(dot(n, h), 0.0), nl = max(dot(n, l), 0.0), nv = max(dot(n, v), 0.0), lh = max(dot(l, h), 0.0);
    float d = nh * nh * (a2 - 1.0) + 1.0;
    return min(nl * a2 / (PI * d * d) * 0.25 / max(lh * lh * (a + 0.5), 0.05), 40.0);
}

vec3 sunlight(vec3 player, vec3 normal, float sky, float sss, float jitter) {
#ifdef OVERWORLD
    vec3 l = lightDir();
    float ndl = max(dot(normal, l), 0.0), open = smoothstep(0.10, 0.60, sky);
    float diffuse = mix(ndl, 0.40 + 0.24 * ndl, sss);
    if (diffuse * open <= 0.0) return vec3(0.0);
    vec3 s = shadowAt(player, sss > 0.5 ? vec3(0.0, 1.0, 0.0) : normal, sss > 0.5 ? 0.6 : ndl, jitter) * cloudShadow(player + cameraPosition, l);
    // Leaves and grass glow when the sun is behind them.
    float through = 1.0 + sss * 1.5 * pow(max(dot(normalize(player), l), 0.0), 5.0);
    return directLight() * diffuse * open * s * through;
#else
    return vec3(0.0);
#endif
}

// Complete lighting for things that are blended and so cannot wait for the deferred pass.
vec3 shade(vec3 albedo, vec3 normal, vec2 lm, vec3 player, float sss, float emission, float jitter) {
    vec3 light = ambientLight(normal, lm) + lampLight(player, normal, lm.x) + sunlight(player, normal, lm.y, sss, jitter);
#ifdef END
    light += directLightEnd(normal);
#endif
    light += vec3(0.6, 0.75, 1.0) * flash(player) * lm.y * lm.y;
    return albedo * (light + emission);
}
