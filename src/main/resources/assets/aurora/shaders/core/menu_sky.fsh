#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <aurora:sdf.glsl>

// ColorModulator: x time (s), y fade-in, z intensity. ModelOffset.xy: parallax. TextureMat columns: accent, secondary, tertiary, base.

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float noise1(float x) {
    float i = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(aurora_hash(vec2(i, 7.0)), aurora_hash(vec2(i + 1.0, 7.0)), f);
}

float noise2(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(aurora_hash(i), aurora_hash(i + vec2(1, 0)), f.x), mix(aurora_hash(i + vec2(0, 1)), aurora_hash(i + vec2(1, 1)), f.x), f.y);
}

float fbm1(float x) {
    return noise1(x) * 0.55 + noise1(x * 2.1 + 13.0) * 0.28 + noise1(x * 4.3 + 41.0) * 0.17;
}

// Stepped heightline: the world stays made of blocks even at the horizon.
float ridge(float x, float cell, float seed, float amp) {
    float c = floor(x / cell) * cell;
    return floor(fbm1(c * 1.7 + seed) * amp / cell) * cell;
}

vec3 curtains(vec2 p, float t) {
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float depth = 1.0 + fi * 0.45;
        float x = p.x * depth * 0.8 + fi * 3.7;
        float base = 0.30 + fi * 0.085 + 0.17 * (fbm1(x * 0.9 + t * 0.021 * (1.0 + fi * 0.3) + fi * 9.0) - 0.5)
            + 0.03 * sin(x * 2.3 + t * 0.11 + fi);
        float h = p.y - base;
        // Sharp lower hem, long upward fade.
        float hem = smoothstep(-0.018, 0.02, h);
        float body = hem * exp(-max(h, 0.0) * (4.6 + fi * 0.9));
        float rays = 0.45 + 0.55 * noise2(vec2(x * 13.0 + t * 0.05, t * 0.10 + fi * 5.0));
        rays *= 0.7 + 0.3 * noise1(x * 47.0 - t * 0.21);
        float patches = smoothstep(0.30, 0.78, fbm1(x * 0.55 - t * 0.013 + fi * 17.0));
        vec3 low = mix(TextureMat[2].rgb, TextureMat[0].rgb, 0.25 * fi);
        vec3 col = mix(low, TextureMat[1].rgb, smoothstep(0.02, 0.36, h));
        sum += col * body * rays * patches / depth;
    }
    return sum;
}

vec3 sky(vec2 p, float t) {
    vec3 base = TextureMat[3].rgb;
    vec3 zenith = base * 0.55;
    vec3 horizon = mix(base, TextureMat[0].rgb, 0.17) * 1.15;
    vec3 c = mix(horizon, zenith, smoothstep(0.02, 0.75, p.y));
    vec2 g = p * 190.0;
    vec2 cell = floor(g);
    float r = aurora_hash(cell);
    if (r > 0.985) {
        vec2 q = abs(fract(g) - 0.5);
        float twinkle = 0.75 + 0.25 * sin(t * (0.4 + r * 1.3) + r * 900.0);
        c += vec3(0.75, 0.85, 1.0) * step(max(q.x, q.y), 0.10 + 0.16 * fract(r * 91.7)) * twinkle * smoothstep(0.12, 0.5, p.y) * (0.25 + 0.75 * fract(r * 517.0));
    }
    return c + curtains(p, t) * ColorModulator.z * 1.25;
}

void main() {
    float aspect = ScreenSize.x / ScreenSize.y;
    vec2 p = vec2((texCoord.x - 0.5) * aspect, texCoord.y);
    float t = ColorModulator.x;
    vec2 par = ModelOffset.xy;
    const float WATER = 0.17;
    vec2 s = p + par * 0.012;
    bool water = p.y < WATER;
    if (water) {
        // Quantised ripples: broad near the viewer, fine at the shoreline.
        float depth = (WATER - p.y) / WATER;
        float rows = floor(p.y * 170.0 / (0.35 + depth));
        float shift = (noise2(vec2(rows * 0.7, t * 0.35)) - 0.5) * 0.030 * depth;
        s.y = WATER + (WATER - p.y) * 1.55;
        s.x += shift;
    }
    float yy = s.y - WATER;
    vec3 c = sky(vec2(s.x, yy + 0.02), t);
    vec3 fog = mix(TextureMat[3].rgb, TextureMat[0].rgb, 0.16);
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float cell = 0.0065 + fi * 0.0045;
        float x = s.x + par.x * (0.010 + 0.014 * fi) + 20.0 + fi * 31.0;
        float valley = smoothstep(0.05, 1.1, abs(p.x + 0.1 - fi * 0.12)); // open centre keeps the composition airy
        float h = ridge(x, cell, fi * 11.0, 0.26 - fi * 0.055) * mix(0.42, 1.0, valley) - 0.012 * fi;
        h = floor(h / cell) * cell;
        if (yy < h) {
            float cx = floor(x / cell), cy = floor(yy / cell);
            float face = 0.94 + 0.12 * aurora_hash(vec2(cx, cy + fi * 40.0));
            vec3 rock = mix(fog, TextureMat[3].rgb * 0.38, 0.40 + 0.29 * fi) * face;
            float top = step(h - cell, yy);
            rock += TextureMat[2].rgb * top * 0.055 * ColorModulator.z;
            c = mix(rock, fog, 0.55 * exp(-yy * 26.0) * (1.0 - fi * 0.3));
        }
    }
    if (water) {
        float depth = (WATER - p.y) / WATER;
        c = c * mix(0.62, 0.30, depth) + TextureMat[3].rgb * 0.12;
        c += TextureMat[0].rgb * 0.05 * exp(-depth * 18.0);
    }
    vec2 v = texCoord - 0.5;
    c *= 1.0 - dot(v, v) * 0.55;
    c += (aurora_hash(gl_FragCoord.xy + fract(t) * 61.0) - 0.5) / 255.0;
    fragColor = vec4(mix(TextureMat[3].rgb * 0.5, c, ColorModulator.y), 1.0);
}
