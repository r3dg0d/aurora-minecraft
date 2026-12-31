// Signed distance to a box with per-corner radii (tl, tr, br, bl), y pointing down.
float aurora_box(vec2 p, vec2 b, vec4 r) {
    vec2 side = p.x > 0.0 ? r.yz : r.xw;
    float radius = min(p.y > 0.0 ? side.y : side.x, min(b.x, b.y));
    vec2 q = abs(p) - b + radius;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
}

// Size of one screen pixel in GUI units; constant across an axis-aligned quad.
float aurora_pixel(vec2 local) {
    return max(length(vec2(dFdx(local.x), dFdy(local.x))), length(vec2(dFdx(local.y), dFdy(local.y))));
}

float aurora_coverage(float d, float px) {
    return clamp(0.5 - d / px, 0.0, 1.0);
}

float aurora_hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}
