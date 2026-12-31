// Marches a ray across the screen, then narrows down where it crossed the surface.
vec4 traceScreen(sampler2D scene, sampler2D depths, vec3 origin, vec3 dir, float jitter, int steps, float lod) {
    if (steps == 0) return vec4(0.0);
    float stride = max(0.12, -origin.z * 0.012);
    vec3 at = origin + dir * stride * (0.4 + jitter), last = origin;
    float grow = steps > 30 ? 1.16 : steps > 16 ? 1.27 : 1.55;
    for (int i = 0; i < steps; i++) {
        if (at.z > -near) break;
        vec3 s = screenFromView(at);
        if (any(lessThan(s.xy, vec2(0.0))) || any(greaterThan(s.xy, vec2(1.0)))) break;
        float d = texture(depths, s.xy).r;
        if (d < s.z && d < 1.0 && d > 0.56) {
            float behind = viewFromDepth(s.xy, d).z - at.z;
            if (behind < length(at - last) * 1.6 + 0.4) {
                vec3 a = last, b = at;
                for (int k = 0; k < 5; k++) {
                    vec3 m = (a + b) * 0.5, sm = screenFromView(m);
                    if (texture(depths, sm.xy).r < sm.z) { b = m; s = sm; } else a = m;
                }
                vec2 edge = smoothstep(vec2(0.0), vec2(0.10), s.xy) * smoothstep(vec2(0.0), vec2(0.10), 1.0 - s.xy);
                return vec4(textureLod(scene, s.xy, lod).rgb, edge.x * edge.y);
            }
        }
        last = at;
        stride *= grow;
        at += dir * stride;
    }
    return vec4(0.0);
}
