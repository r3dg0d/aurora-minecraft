#include "/lib/settings.glsl"

uniform mat4 gbufferModelView, gbufferModelViewInverse, gbufferProjection, gbufferProjectionInverse, gbufferPreviousModelView, gbufferPreviousProjection;
uniform mat4 shadowModelView, shadowProjection;
uniform vec3 cameraPosition, previousCameraPosition, sunPosition, shadowLightPosition, fogColor;
uniform vec4 lightningBoltPosition;
uniform float frameTimeCounter, frameTime, rainStrength, wetness, far, near, viewWidth, viewHeight, moistAir, snowyAir;
uniform int isEyeInWater, worldTime, worldDay, frameCounter;
uniform ivec2 eyeBrightnessSmooth;
uniform sampler2D noisetex;

const float PI = 3.14159265;
const int noiseTextureResolution = 256;

vec3 toLinear(vec3 c) { return pow(c, vec3(2.2)); }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
float sq(float x) { return x * x; }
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
    return textureLod(noisetex, (i + f + 0.5) / 256.0, 0.0).r;
}

// Value and gradient. The lattice comes from the texture, the interpolation is exact, so slopes stay smooth.
vec3 noiseSlope(vec2 p) {
    ivec2 i = ivec2(floor(p));
    vec2 f = fract(p), u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0), du = 30.0 * f * f * (f * (f - 2.0) + 1.0);
    float a = texelFetch(noisetex, i & 255, 0).r, b = texelFetch(noisetex, (i + ivec2(1, 0)) & 255, 0).r;
    float c = texelFetch(noisetex, (i + ivec2(0, 1)) & 255, 0).r, d = texelFetch(noisetex, (i + 1) & 255, 0).r;
    return vec3(a + (b - a) * u.x + (c - a) * u.y + (a - b - c + d) * u.x * u.y, du * (vec2(b - a, c - a) + (a - b - c + d) * u.yx));
}

float noise1(float x) { return noise2(vec2(x, 7.5)); }

// The green channel holds the red one moved by one slice step, so a single fetch gives two layers of a 3D lattice.
float noise3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec2 rg = textureLod(noisetex, (i.xy + vec2(37.0, 17.0) * i.z + f.xy + 0.5) / 256.0, 0.0).rg;
    return mix(rg.r, rg.g, f.z);
}

// Interleaved gradient noise; with temporal smoothing on it moves every frame.
float dither(vec2 pixel) {
#ifdef TAA
    pixel += float(frameCounter % 64) * 5.588238;
#endif
    return fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715))));
}

// Sub-pixel camera offset in clip space.
vec2 taaOffset() {
#ifdef TAA
    vec2 r = fract(vec2(0.7548777, 0.5698403) * float(frameCounter % 16 + 1)) - 0.5;
    return r * 2.0 / vec2(viewWidth, viewHeight);
#else
    return vec2(0.0);
#endif
}

vec3 viewFromDepth(vec2 uv, float depth) {
    vec3 ndc = vec3(uv, depth) * 2.0 - 1.0;
    ndc.xy -= taaOffset();
    vec4 v = gbufferProjectionInverse * vec4(ndc, 1.0);
    return v.xyz / v.w;
}

vec3 playerFromView(vec3 view) { return (gbufferModelViewInverse * vec4(view, 1.0)).xyz; }

vec3 screenFromView(vec3 view) {
    vec4 c = gbufferProjection * vec4(view, 1.0);
    c.xyz /= c.w;
    c.xy += taaOffset();
    return c.xyz * 0.5 + 0.5;
}


// Where a point, relative to the camera, was on the last frame's screen. This frame's sub-pixel offset is added back,
// so that a still picture maps exactly onto itself. z is its distance from the last camera.
vec3 previousScreen(vec3 player, bool sky) {
    vec3 p = sky ? player : player + cameraPosition - previousCameraPosition;
    vec4 v = gbufferPreviousModelView * vec4(p, sky ? 0.0 : 1.0);
    vec4 c = gbufferPreviousProjection * vec4(v.xyz, 1.0);
    return vec3((c.xy / c.w + taaOffset()) * 0.5 + 0.5, length(v.xyz));
}

vec2 octWrap(vec2 v) { return (1.0 - abs(v.yx)) * vec2(v.x >= 0.0 ? 1.0 : -1.0, v.y >= 0.0 ? 1.0 : -1.0); }
vec2 packNormal(vec3 n) {
    n /= abs(n.x) + abs(n.y) + abs(n.z);
    return (n.y >= 0.0 ? n.xz : octWrap(n.xz)) * 0.5 + 0.5;
}
vec3 unpackNormal(vec2 e) {
    e = e * 2.0 - 1.0;
    vec3 n = vec3(e.x, 1.0 - abs(e.x) - abs(e.y), e.y);
    if (n.y < 0.0) n.xz = octWrap(n.xz);
    return normalize(n);
}
float pack2(vec2 v) { return dot(floor(clamp(v, 0.0, 1.0) * 255.0 + 0.5), vec2(1.0, 256.0)) / 65535.0; }
vec2 unpack2(float f) { float i = floor(f * 65535.0 + 0.5); return vec2(mod(i, 256.0), floor(i / 256.0)) / 255.0; }

mat3 basis(vec3 n) {
    vec3 t = normalize(abs(n.y) < 0.99 ? cross(n, vec3(0, 1, 0)) : cross(n, vec3(1, 0, 0)));
    return mat3(t, cross(t, n), n);
}

// Distance along a ray at which it enters and leaves a horizontal layer.
vec2 layerSpan(float height, float dirY, float bottom, float top) {
    float a = (bottom - height) / dirY, b = (top - height) / dirY;
    return vec2(max(min(a, b), 0.0), max(a, b));
}

float schlick(float cosine) { return pow(clamp(1.0 - cosine, 0.0, 1.0), 5.0); }

// Lightning as light from its bolt: brightness at a point relative to the camera.
float flash(vec3 player) {
    return lightningBoltPosition.w * 1.6 / (1.0 + dot(player.xz - lightningBoltPosition.xz, player.xz - lightningBoltPosition.xz) * 0.0002);
}
