#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
uniform sampler2D colortex0, colortex6, depthtex0;
in vec2 uv;
/* RENDERTARGETS: 0,6 */
layout(location = 0) out vec4 color;
layout(location = 1) out vec4 history;

vec3 squeeze(vec3 c) { return c / (1.0 + max(c.r, max(c.g, c.b))); }
vec3 expand(vec3 c) { return c / max(1.0 - max(c.r, max(c.g, c.b)), 1e-3); }
vec3 toYcc(vec3 c) { return vec3(dot(c, vec3(0.25, 0.5, 0.25)), 0.5 * (c.r - c.b), dot(c, vec3(-0.25, 0.5, -0.25))); }
vec3 toRgb(vec3 c) { float t = c.x - c.z; return vec3(t + c.y, c.x + c.z, t - c.y); }

// Catmull-Rom sampling in five fetches keeps the history sharp while the camera moves.
vec3 sharpHistory(vec2 at) {
    vec2 size = vec2(viewWidth, viewHeight), p = at * size, c = floor(p - 0.5) + 0.5, f = p - c;
    vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f)), w1 = 1.0 + f * f * (-2.5 + 1.5 * f), w2 = f * (0.5 + f * (2.0 - 1.5 * f)), w3 = f * f * (-0.5 + 0.5 * f), w12 = w1 + w2;
    vec2 t0 = (c - 1.0) / size, t3 = (c + 2.0) / size, t12 = (c + w2 / w12) / size;
    vec4 s = vec4(texture(colortex6, vec2(t12.x, t0.y)).rgb, 1.0) * w12.x * w0.y + vec4(texture(colortex6, vec2(t0.x, t12.y)).rgb, 1.0) * w0.x * w12.y
        + vec4(texture(colortex6, t12).rgb, 1.0) * w12.x * w12.y + vec4(texture(colortex6, vec2(t3.x, t12.y)).rgb, 1.0) * w3.x * w12.y
        + vec4(texture(colortex6, vec2(t12.x, t3.y)).rgb, 1.0) * w12.x * w3.y;
    return max(s.rgb / s.a, 0.0);
}

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    vec3 mid = texelFetch(colortex0, at, 0).rgb;
    float own = texelFetch(depthtex0, at, 0).r;
    float self = length(playerFromView(viewFromDepth(uv, own)));
    if (own >= 1.0) self = 1e5;
#ifndef TAA
    color = vec4(mid, 1.0);
    history = vec4(squeeze(mid), self);
#else
    vec3 mean = vec3(0.0), dev = vec3(0.0), lo = vec3(1e9), hi = vec3(-1e9);
    float near_ = own;
    ivec2 pick = at;
    ivec2 last = ivec2(viewWidth, viewHeight) - 1;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        ivec2 q = clamp(at + ivec2(x, y), ivec2(0), last);
        vec3 s = toYcc(squeeze(texelFetch(colortex0, q, 0).rgb));
        mean += s; dev += s * s; lo = min(lo, s); hi = max(hi, s);
        float d = texelFetch(depthtex0, q, 0).r;
        if (d < near_) { near_ = d; pick = q; }
    }
    mean /= 9.0;
    dev = sqrt(max(dev / 9.0 - mean * mean, 0.0));
    vec3 now = squeeze(mid), result = now;
    if (near_ > 0.56) { // the hand moves with the camera
        vec2 quv = (vec2(pick) + 0.5) / vec2(viewWidth, viewHeight);
        vec3 p = playerFromView(viewFromDepth(quv, near_));
        vec2 was = near_ >= 1.0 ? previousScreen(p - gbufferModelViewInverse[3].xyz, true).xy : previousScreen(p, false).xy;
        was += uv - quv;
        if (all(greaterThan(was, vec2(0.0))) && all(lessThan(was, vec2(1.0)))) {
            vec3 old = toYcc(sharpHistory(was));
            float speed = length((was - uv) * vec2(viewWidth, viewHeight)), wide = mix(2.6, 1.30, clamp(speed * 2.0, 0.0, 1.0));
            // Clip towards the mean rather than clamping per channel, so rejected history keeps its hue.
            vec3 a = max(lo, mean - dev * wide), b = min(hi, mean + dev * wide), m = (a + b) * 0.5, e = (b - a) * 0.5 + 1e-4, o = old - m, u = abs(o / e);
            float far_ = max(u.x, max(u.y, u.z));
            old = toRgb(far_ > 1.0 ? m + o / far_ : old);
            result = mix(now, old, mix(0.955, 0.86, clamp(speed * 0.05, 0.0, 1.0)));
        }
    } else {
        vec3 old = toYcc(texture(colortex6, uv).rgb);
        result = mix(now, toRgb(clamp(old, max(lo, mean - dev), min(hi, mean + dev))), 0.80);
    }
    color = vec4(expand(clamp(result, 0.0, 0.998)), 1.0);
    history = vec4(max(result, 0.0), self);
#endif
}
#endif
