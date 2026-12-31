#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
// Edge-aware blur of the occlusion and traced light. STEP grows from pass to pass.
#if STEP == 1
uniform sampler2D colortex7;
#define SOURCE colortex7
#else
uniform sampler2D colortex8;
#define SOURCE colortex8
#endif
uniform sampler2D colortex3, depthtex0;
in vec2 uv;
/* RENDERTARGETS: 8 */
layout(location = 0) out vec4 result;

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    vec4 mid = texelFetch(SOURCE, at, 0);
    float depth = texelFetch(depthtex0, at, 0).r;
    result = mid;
    if (depth >= 1.0 || depth < 0.56) return;
    vec3 p = viewFromDepth(uv, depth), n = unpackNormal(texelFetch(colortex3, at, 0).ba), nv = mat3(gbufferModelView) * n;
    vec4 sum = mid;
    float total = 1.0, own = luma(mid.rgb);
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        if (x == 0 && y == 0) continue;
        ivec2 q = at + ivec2(x, y) * STEP;
        vec2 quv = (vec2(q) + 0.5) / vec2(viewWidth, viewHeight);
        float d = texelFetch(depthtex0, q, 0).r;
        if (d >= 1.0 || d < 0.56) continue;
        vec4 s = texelFetch(SOURCE, q, 0);
        float w = x == 0 || y == 0 ? 0.75 : 0.55;
        w *= exp(-abs(dot(viewFromDepth(quv, d) - p, nv)) * 18.0 / (1.0 - p.z * 0.02));
        w *= pow(max(dot(n, unpackNormal(texelFetch(colortex3, q, 0).ba)), 0.0), 16.0);
#ifdef TRACED_GI
        w *= exp(-abs(luma(s.rgb) - own) / (own * 1.6 + 0.02));
#endif
        sum += s * w;
        total += w;
    }
    result = sum / total;
}
#endif
