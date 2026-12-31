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

vec3 shadowAt(vec3 player, vec3 normal, float ndl, float jitter) {
#if defined SHADOWS && !defined NETHER && !defined END
    float dist = length(player);
    float fade = smoothstep(shadowDistance * 0.80, shadowDistance * 0.98, dist);
    if (fade >= 1.0) return vec3(1.0);
    float texel = (0.14 + 0.86 * min(1.0, dist / shadowDistance)) * 2.0 * shadowDistance / float(shadowMapResolution);
    vec3 clip = shadowSpace(player + normal * texel * (1.2 + 1.8 * (1.0 - ndl)));
    float radius = 0.055 * SHADOW_SOFTNESS / shadowDistance;
    vec3 sum = vec3(0.0);
    for (int i = 0; i < SHADOW_SAMPLES; i++) {
        float r = sqrt((float(i) + 0.5) / float(SHADOW_SAMPLES)), an = float(i) * 2.39996 + jitter * 2.0 * PI;
        vec3 s = bendShadow(clip + vec3(vec2(cos(an), sin(an)) * r * radius, 0.0)) * 0.5 + 0.5;
        float solid = step(s.z - 0.00006, texture(shadowtex1, s.xy).r);
        float any = step(s.z - 0.00006, texture(shadowtex0, s.xy).r);
        vec4 tint = texture(shadowcolor0, s.xy);
        sum += solid * mix(toLinear(tint.rgb) * (1.0 - tint.a * 0.5), vec3(1.0), any);
    }
    return mix(sum / float(SHADOW_SAMPLES), vec3(1.0), fade);
#else
    return vec3(1.0);
#endif
}
#endif
