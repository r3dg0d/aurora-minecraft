// More texels near the player, fewer far away.
vec3 bendShadow(vec3 clip) {
    clip.xy /= length(clip.xy) * 0.86 + 0.14;
    clip.z *= 0.25;
    return clip;
}

#ifdef READ_SHADOW
uniform sampler2D shadowtex0, shadowtex1, shadowcolor0;

vec3 shadowSpace(vec3 player) {
    return (shadowProjection * (shadowModelView * vec4(player, 1.0))).xyz;
}

// What glass or water in front of a texel does to light. Values above one are caustics.
vec3 shadowTint(vec2 uv) { vec3 c = texture(shadowcolor0, uv).rgb; return c * c * 2.5; }

float shadowFade(float dist) { return smoothstep(shadowDistance * 0.80, shadowDistance * 0.98, dist); }

vec3 shadowOnce(vec3 player) {
#if defined SHADOWS && defined OVERWORLD
    vec3 s = bendShadow(shadowSpace(player)) * 0.5 + 0.5;
    float solid = step(s.z - 0.00008, texture(shadowtex1, s.xy).r);
    return mix(solid * mix(shadowTint(s.xy), vec3(1.0), step(s.z - 0.00008, texture(shadowtex0, s.xy).r)), vec3(1.0), shadowFade(length(player)));
#else
    return vec3(1.0);
#endif
}

vec3 shadowAt(vec3 player, vec3 normal, float ndl, float jitter) {
#if defined SHADOWS && defined OVERWORLD
    float dist = length(player), fade = shadowFade(dist);
    if (fade >= 1.0) return vec3(1.0);
    float texel = (0.14 + 0.86 * min(1.0, dist / shadowDistance)) * 2.0 * shadowDistance / float(shadowMapResolution);
    vec3 clip = shadowSpace(player + normal * texel * (1.2 + 1.8 * (1.0 - ndl)));
    float base = 0.045 * SHADOW_SOFTNESS / shadowDistance;
    // Penumbra: the further the blocker, the softer the edge.
    float gap = 0.0, found = 0.0;
    vec3 c0 = bendShadow(clip) * 0.5 + 0.5;
    for (int i = 0; i < 4; i++) {
        float an = (float(i) + jitter) * PI * 0.5;
        float z = texture(shadowtex0, bendShadow(clip + vec3(vec2(cos(an), sin(an)) * base * 5.0 * (0.4 + 0.6 * fract(jitter * 7.0 + float(i) * 0.37)), 0.0)).xy * 0.5 + 0.5).r;
        if (z < c0.z - 0.0001) { gap += c0.z - z; found += 1.0; }
    }
    // Depth is stored at a quarter of its range; 256 blocks deep by default.
    float radius = base * (0.5 + min(found > 0.0 ? gap / found * 420.0 : 0.0, 5.0));
    vec3 sum = vec3(0.0);
    for (int i = 0; i < SHADOW_SAMPLES; i++) {
        float r = sqrt((float(i) + 0.5) / float(SHADOW_SAMPLES)), an = float(i) * 2.39996 + jitter * 2.0 * PI;
        vec3 s = bendShadow(clip + vec3(vec2(cos(an), sin(an)) * r * radius, 0.0)) * 0.5 + 0.5;
        float solid = step(s.z - 0.00006, texture(shadowtex1, s.xy).r);
        sum += solid <= 0.0 ? vec3(0.0) : mix(shadowTint(s.xy), vec3(1.0), step(s.z - 0.00006, texture(shadowtex0, s.xy).r));
    }
    return mix(sum / float(SHADOW_SAMPLES), vec3(1.0), fade);
#else
    return vec3(1.0);
#endif
}
#endif
