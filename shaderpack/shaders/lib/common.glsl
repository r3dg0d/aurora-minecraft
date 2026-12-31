#include "/lib/settings.glsl"

uniform mat4 gbufferModelView, gbufferModelViewInverse, gbufferProjection, gbufferProjectionInverse;
uniform mat4 shadowModelView, shadowProjection;
uniform vec3 cameraPosition, sunPosition, shadowLightPosition, fogColor;
uniform float frameTimeCounter, rainStrength, far, near, viewWidth, viewHeight;
uniform int isEyeInWater, worldTime, worldDay, frameCounter;
uniform ivec2 eyeBrightnessSmooth;

const float PI = 3.14159265;

vec3 toLinear(vec3 c) { return pow(c, vec3(2.2)); }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec3 sunDir() { return normalize(mat3(gbufferModelViewInverse) * sunPosition); }
vec3 lightDir() { return normalize(mat3(gbufferModelViewInverse) * shadowLightPosition); }

float hash12(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise2(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1, 0)), f.x), mix(hash12(i + vec2(0, 1)), hash12(i + vec2(1, 1)), f.x), f.y);
}

float noise1(float x) { return noise2(vec2(x, 7.5)); }

// Interleaved gradient noise, shifted every frame.
float dither(vec2 pixel) {
    return fract(52.9829189 * fract(dot(pixel + float(frameCounter % 32) * 5.588238, vec2(0.06711056, 0.00583715))));
}

vec3 viewFromDepth(vec2 uv, float depth) {
    vec4 v = gbufferProjectionInverse * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

vec3 playerFromView(vec3 view) { return (gbufferModelViewInverse * vec4(view, 1.0)).xyz; }
