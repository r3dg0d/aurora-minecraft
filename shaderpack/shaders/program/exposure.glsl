#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
const bool colortex0MipmapEnabled = true;
uniform sampler2D colortex0, colortex10;
in vec2 uv;
/* RENDERTARGETS: 10 */
layout(location = 0) out vec4 adapted;

void main() {
    // Average brightness of the picture, weighted to the middle, followed slowly like an eye would.
    float sum = 0.0, total = 0.0;
    for (int x = 0; x < 6; x++) for (int y = 0; y < 5; y++) {
        vec2 at = (vec2(x, y) + 0.5) / vec2(6.0, 5.0);
        float w = exp(-dot(at - 0.5, at - 0.5) * 4.0);
        sum += log2(luma(textureLod(colortex0, at, 7.0).rgb) + 0.002) * w;
        total += w;
    }
    float now = sum / total, old = texelFetch(colortex10, ivec2(0), 0).r;
    if (isnan(old) || old == 0.0) old = now;
    adapted = vec4(mix(old, now, 1.0 - exp(-frameTime * (now > old ? 2.2 : 1.1))), 0.0, 0.0, 1.0);
}
#endif
