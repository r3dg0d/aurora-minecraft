#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
/*
const int colortex0Format = RGBA16F;
const int colortex1Format = RGBA16;
const int colortex2Format = RGBA8;
const int colortex3Format = RGBA8;
const int colortex4Format = R11F_G11F_B10F;
const int colortex5Format = R11F_G11F_B10F;
const int colortex6Format = RGBA16F;
const int colortex7Format = RGBA16F;
const int colortex8Format = RGBA16F;
const int colortex10Format = R32F;
const int colortex11Format = RGBA16F;
const int colortex12Format = RGBA16F;
const vec4 colortex0ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
const bool colortex4Clear = false;
const bool colortex5Clear = false;
const bool colortex6Clear = false;
const bool colortex7Clear = false;
const bool colortex8Clear = false;
const bool colortex10Clear = false;
const bool colortex11Clear = false;
const bool colortex12Clear = false;
const float wetnessHalflife = 200.0;
const float drynessHalflife = 100.0;
const float eyeBrightnessHalflife = 6.0;
const float centerDepthHalflife = 1.0;
const float ambientOcclusionLevel = 1.0;
const float voxelDistance = 96.0;
*/
uniform sampler2D colortex0, colortex5, colortex10;
in vec2 uv;
layout(location = 0) out vec4 color;

float exposure() {
    float open = clamp(float(eyeBrightnessSmooth.y) / 240.0, 0.0, 1.0);
#ifdef AUTO_EXPOSURE
    // Only part of the way: night stays night and a cave stays a cave.
    float mean = exp2(texelFetch(colortex10, ivec2(0), 0).r);
#if defined NETHER || defined END
    return clamp(pow(0.17 / max(mean, 0.004), 0.38) * 1.15, 0.7, 2.3);
#else
    return clamp(pow(0.22 / max(mean, 0.003), 0.42), 0.50, 2.7);
#endif
#elif defined NETHER || defined END
    return 1.55;
#else
    return mix(1.95, mix(2.3, 1.0, smoothstep(-0.12, 0.15, sunDir().y)), open);
#endif
}

vec3 tone(vec3 c) {
    // Exponential shoulder on luminance keeps hue; blending in a per-channel curve lets highlights turn white.
    float l = luma(c);
    vec3 perChannel = 1.0 - exp(-c), perLuma = c * (1.0 - exp(-l)) / max(l, 1e-5);
    c = clamp(mix(perLuma, perChannel, 0.62 + 0.38 * smoothstep(0.4, 2.0, l)), 0.0, 1.0);
    c = pow(c, vec3(1.0 / 2.2));
    // A gentle S keeps depth in the picture without closing the shadows.
    return mix(c, c * c * (3.0 - 2.0 * c), 0.34);
}

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy), last = ivec2(viewWidth, viewHeight) - 1;
    float k = EXPOSURE * exposure() * 0.95;
    vec3 c = texelFetch(colortex0, at, 0).rgb;
    vec3 glow = texture(colortex5, uv).rgb;
#ifdef OVERWORLD
    float haze = 1.0 + rainStrength * 0.5;
#else
    float haze = 1.25;
#endif
    c = tone(mix(c, glow, BLOOM * 0.26 * haze) * k);
    // Sharpening limited by local contrast, so edges gain no halo.
    vec3 sum = vec3(0.0), lo = c, hi = c;
    for (int i = 0; i < 4 && SHARPEN > 0.0; i++) {
        ivec2 o = i == 0 ? ivec2(1, 0) : i == 1 ? ivec2(-1, 0) : i == 2 ? ivec2(0, 1) : ivec2(0, -1);
        vec3 s = tone(mix(texelFetch(colortex0, clamp(at + o, ivec2(0), last), 0).rgb, glow, BLOOM * 0.26 * haze) * k);
        sum += s; lo = min(lo, s); hi = max(hi, s);
    }
    if (SHARPEN > 0.0) c = clamp(c + (c - sum * 0.25) * SHARPEN * 1.4, lo - 0.02, hi + 0.02);
    float l = luma(c);
    c = max(mix(vec3(l), c, SATURATION * (1.02 - 0.20 * smoothstep(0.30, 0.85, max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b))))), 0.0);
    vec2 v = uv - 0.5;
    c *= 1.0 - VIGNETTE * smoothstep(0.15, 0.65, dot(v, v) * 1.3);
    color = vec4(c + (hash12(gl_FragCoord.xy + float(frameCounter % 64)) - 0.5) / 255.0, 1.0);
}
#endif
