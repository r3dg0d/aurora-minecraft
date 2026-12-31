#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
uniform sampler2D colortex0, depthtex0;
uniform float centerDepthSmooth;
in vec2 uv;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

// Lens effects. Compiled only when one of them is on.
float blurSize(vec2 at) {
    float d = texture(depthtex0, at).r;
    if (d < 0.56) return 0.0;
    float z = -viewFromDepth(at, d).z, focus = -viewFromDepth(vec2(0.5), max(centerDepthSmooth, 0.57)).z;
    return clamp((1.0 / max(focus, 0.3) - 1.0 / z) * 0.030 * APERTURE * gbufferProjection[1][1], -0.012, 0.012);
}

void main() {
    vec3 c = texture(colortex0, uv).rgb;
    float jitter = dither(gl_FragCoord.xy);
#ifdef DEPTH_OF_FIELD
    {
        float own = abs(blurSize(uv));
        vec3 sum = c;
        float total = 1.0;
        const int N = 48;
        for (int i = 1; i < N; i++) {
            float r = sqrt((float(i) + jitter - 0.5) / float(N)), an = float(i) * 2.39996;
            vec2 at = uv + vec2(cos(an) * viewHeight / viewWidth, sin(an)) * r * 0.012;
            float reach = abs(blurSize(at)), need = r * 0.012;
            // A sample counts if its own disc, or this pixel's when it lies behind, is wide enough.
            float w = smoothstep(need - 0.0012, need, min(reach, max(own, reach * 0.35)));
            vec3 s = min(texture(colortex0, at).rgb, vec3(14.0));
            sum += s * w;
            total += w;
        }
        c = sum / total;
    }
#endif
#ifdef MOTION_BLUR
    {
        float d = texture(depthtex0, uv).r;
        if (d > 0.56) {
            vec3 p = playerFromView(viewFromDepth(uv, d));
            vec2 v = uv - previousScreen(d >= 1.0 ? p - gbufferModelViewInverse[3].xyz : p, d >= 1.0).xy;
            v *= 0.5 * clamp(0.0111 / max(frameTime, 0.002), 0.25, 3.0); // same shutter at any frame rate
            float len = length(v);
            v *= min(len, 0.035) / max(len, 1e-6);
            if (len * viewHeight > 1.0) {
                vec3 sum = vec3(0.0);
                float total = 0.0;
                for (int i = 0; i < 10; i++) {
                    vec2 at = uv - v * ((float(i) + jitter) / 10.0 - 0.5);
                    float w = step(0.56, texture(depthtex0, at).r) + 1e-4;
                    sum += texture(colortex0, at).rgb * w;
                    total += w;
                }
                c = sum / total;
            }
        }
    }
#endif
    color = vec4(c, 1.0);
}
#endif
