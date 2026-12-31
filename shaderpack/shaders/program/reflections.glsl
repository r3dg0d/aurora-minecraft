#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
#include "/lib/sky.glsl"
#include "/lib/clouds.glsl"
#include "/lib/reflect.glsl"
uniform sampler2D colortex0, colortex1, colortex2, colortex4, colortex8, depthtex0;
in vec2 uv;
/* RENDERTARGETS: 0,4 */
layout(location = 0) out vec4 color;
layout(location = 1) out vec4 copy;

// Reflections on solid things: wet ground, metal, ice, polished stone.
void main() {
    color = texture(colortex0, uv);
    float depth = texture(depthtex0, uv).r;
    vec4 g = texture(colortex1, uv);
    float smoothness = unpack2(g.w).x;
    if (depth < 1.0 && depth > 0.56 && smoothness > 0.45) {
        vec4 base = texture(colortex2, uv);
        vec3 view = viewFromDepth(uv, depth), n = mat3(gbufferModelView) * unpackNormal(g.xy), v = normalize(view), albedo = toLinear(base.rgb);
        float sky = unpack2(g.z).y, jitter = dither(gl_FragCoord.xy), rough = sq(1.0 - smoothness);
        float turn = hash12(gl_FragCoord.xy + float(frameCounter % 64)) * 2.0 * PI, tilt = rough * sqrt(jitter) * 0.8;
        mat3 b = basis(n);
        vec3 h = normalize(b * vec3(cos(turn) * tilt, sin(turn) * tilt, 1.0));
        vec3 r = reflect(v, h);
        if (dot(r, n) < 0.0) r = reflect(r, n);
        bool metal = base.a > 0.90;
        vec3 f0 = metal ? mix(albedo, vec3(luma(albedo)), 0.1) * 1.1 : vec3(base.a);
        vec3 f = f0 + (max(vec3(smoothness), f0) - f0) * schlick(dot(-v, h));
        float strength = smoothstep(0.45, 0.65, smoothness);
        if (max(f.r, max(f.g, f.b)) * strength > 0.012) {
            vec4 hit = traceScreen(colortex4, depthtex0, view + n * 0.03, r, jitter, REFLECTION_STEPS, 0.0);
            vec3 dir = mat3(gbufferModelViewInverse) * r, far;
#ifdef OVERWORLD
            dir.y = abs(dir.y);
            vec3 sun = sunDir();
            far = atmosphere(dir, sun);
#if AURORA_NIGHTS > 0
            far += aurora(dir, sun, 8, jitter);
#endif
#if CLOUD_STEPS > 0
            if (smoothness > 0.8) { vec4 cl = marchClouds(dir, sun, 1e9, 6, jitter); far = far * cl.a + cl.rgb; }
#endif
            far *= smoothstep(0.35, 0.95, sky);
            far += vec3(0.004);
#else
            far = fullSky(dir, vec3(0, 1, 0), 0, jitter);
#endif
            vec3 seen = mix(min(far, vec3(6.0)), min(hit.rgb, vec3(8.0)), hit.a) ;
#ifdef OCCLUSION
            seen *= mix(0.35, 1.0, texture(colortex8, uv).a);
#endif
            color.rgb = mix(color.rgb, color.rgb * (metal ? 1.0 : 1.0 - luma(f)) + seen * f, strength);
        }
    }
    copy = color;
}
#endif
