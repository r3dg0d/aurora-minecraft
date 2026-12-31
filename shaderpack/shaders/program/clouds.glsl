#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
#include "/lib/sky.glsl"
#include "/lib/clouds.glsl"
uniform sampler2D colortex11, depthtex0;
in vec2 uv;
/* RENDERTARGETS: 11 */
layout(location = 0) out vec4 cloud;

// Clouds at half resolution, blended over a few frames.
void main() {
    float depth = texture(depthtex0, uv).r;
    vec2 px = 0.75 / vec2(viewWidth, viewHeight);
    // The furthest of four depths, so sky next to a silhouette is not cut short.
    depth = max(max(texture(depthtex0, uv + px).r, texture(depthtex0, uv - px).r), max(depth, texture(depthtex0, uv + vec2(px.x, -px.y)).r));
    vec3 player = playerFromView(viewFromDepth(uv, depth));
    vec3 dir = normalize(player - gbufferModelViewInverse[3].xyz);
    bool sky = depth >= 1.0;
    cloud = marchClouds(dir, sunDir(), sky || length(player.xz) > 0.74 * far ? 1e9 : length(player), CLOUD_STEPS, dither(gl_FragCoord.xy));
#ifdef TAA
    vec3 was = previousScreen(dir * 2000.0, false);
    if (all(greaterThan(was.xy, vec2(0.0))) && all(lessThan(was.xy, vec2(1.0)))) {
        vec4 old = texture(colortex11, was.xy);
        cloud = mix(cloud, old, abs(old.a - cloud.a) > 0.6 && !sky ? 0.0 : 0.88);
    }
#endif
}
#endif
