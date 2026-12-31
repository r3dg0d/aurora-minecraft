#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
/*
const int colortex0Format = R11F_G11F_B10F;
const int colortex4Format = R11F_G11F_B10F;
const int colortex5Format = R11F_G11F_B10F;
const bool colortex4Clear = false;
const bool colortex5Clear = false;
*/
uniform sampler2D colortex0, colortex5;
in vec2 uv;
layout(location = 0) out vec4 color;

void main() {
    vec3 c = mix(texture(colortex0, uv).rgb, texture(colortex5, uv).rgb, BLOOM * 0.30);
    float open = clamp(float(eyeBrightnessSmooth.y) / 240.0, 0.0, 1.0);
#if defined NETHER || defined END
    float adapt = 1.55;
#else
    // Eyes adjust to caves and to night, though never all the way.
    float adapt = mix(1.95, mix(2.3, 1.0, smoothstep(-0.12, 0.15, sunDir().y)), open);
#endif
    c *= EXPOSURE * adapt * 0.92;
    float l = luma(c);
    c = max(mix(vec3(l), c, SATURATION * 0.94), 0.0);
    // Exponential shoulder on luminance keeps hue; blending in a per-channel curve lets highlights turn white.
    vec3 perChannel = 1.0 - exp(-c);
    vec3 perLuma = c * (1.0 - exp(-l)) / max(l, 1e-5);
    c = clamp(mix(perLuma, perChannel, 0.6 + 0.4 * smoothstep(0.4, 2.0, l)), 0.0, 1.0);
    c = pow(c, vec3(1.0 / 2.2));
    c = mix(c, c * c * (3.0 - 2.0 * c), 0.30);
    color = vec4(c + (hash12(gl_FragCoord.xy) - 0.5) / 255.0, 1.0);
}
#endif
