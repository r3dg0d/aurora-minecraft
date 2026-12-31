#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
const bool colortex0MipmapEnabled = true;
uniform sampler2D colortex0;
in vec2 uv;
/* RENDERTARGETS: 5 */
layout(location = 0) out vec4 bloom;

vec3 level(float lod) {
    vec2 px = exp2(lod) / vec2(viewWidth, viewHeight);
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) {
        float w = exp(-float(x * x + y * y) * 0.38);
        sum += min(textureLod(colortex0, uv + vec2(x, y) * px, lod).rgb, vec3(12.0)) * w;
        total += w;
    }
    return sum / total;
}

void main() {
#ifdef BLOOM_OFF
    bloom = vec4(0.0);
#else
    bloom = vec4(level(2.0) * 0.36 + level(3.5) * 0.28 + level(5.0) * 0.22 + level(6.2) * 0.14, 1.0);
#endif
}
#endif
