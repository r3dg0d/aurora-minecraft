#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <aurora:sdf.glsl>

// ModelViewMat: clip space to world direction. ColorModulator: x time (s), y strength, z steps. TextureMat columns: hem, middle, top colour.

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float noise2(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(aurora_hash(i), aurora_hash(i + vec2(1, 0)), f.x), mix(aurora_hash(i + vec2(0, 1)), aurora_hash(i + vec2(1, 1)), f.x), f.y);
}

float noise1(float x) {
    float i = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(aurora_hash(vec2(i, 7.0)), aurora_hash(vec2(i + 1.0, 7.0)), f);
}

float fbm1(float x) {
    return noise1(x) * 0.62 + noise1(x * 2.13 + 13.0) * 0.27 + noise1(x * 4.37 + 41.0) * 0.11;
}

// Curtains seen from above: a few long meandering lines of even thickness, combed into rays along their length.
float sheets(vec2 p, float a, float t) {
    vec2 warp = vec2(noise2(p * 0.45 + vec2(t * 0.012, 3.0)), noise2(p * 0.45 + vec2(8.0, -t * 0.010))) - 0.5;
    p += warp * 1.7;
    float sum = 0.0;
    for (int k = 0; k < 4; k++) {
        float fk = float(k);
        float angle = 0.35 + fk * 0.21;
        vec2 q = mat2(cos(angle), -sin(angle), sin(angle), cos(angle)) * p;
        float course = (fk - 1.5) * 1.75 + (fbm1(q.x * 0.33 + fk * 19.0 + t * 0.006) - 0.5) * 3.0 + 0.10 * sin(q.x * 3.1 + t * 0.16 + fk * 2.0);
        float d = q.y - course;
        float sheet = exp(-d * d * 190.0) + 0.16 * exp(-abs(d) * 5.5);
        float comb = noise1(q.x * 6.5 + t * 0.10 + fk * 31.0) * (0.55 + 0.45 * noise1(q.x * 23.0 - t * 0.31));
        // Rays reach different heights; the hem stays continuous.
        float reach = mix(1.0, smoothstep(0.02, 0.75, comb * 1.35 - a * 0.42), smoothstep(0.0, 0.16, a));
        float extent = smoothstep(0.30, 0.68, noise1(q.x * 0.31 - t * 0.008 + fk * 57.0));
        sum += sheet * reach * (0.35 + comb) * extent;
    }
    return sum;
}

void main() {
    vec4 far = ModelViewMat * vec4(texCoord * 2.0 - 1.0, 0.5, 1.0);
    vec3 d = normalize(far.xyz / far.w);
    float horizon = smoothstep(0.03, 0.30, d.y);
    if (horizon <= 0.0) {
        discard;
    }
    float t = ColorModulator.x;
    int steps = int(ColorModulator.z);
    float jitter = aurora_hash(gl_FragCoord.xy + fract(t * 7.0) * 113.0);
    vec3 sum = vec3(0.0);
    float norm = 0.0;
    for (int i = 0; i < steps; i++) {
        float a = (float(i) + jitter) / float(steps); // 0 at the hem, 1 at the top of the curtain
        float height = 1.0 + a * 0.85;
        vec2 p = d.xz * height / (d.y + 0.16) * 1.35;
        float density = sheets(p, a, t);
        float body = smoothstep(0.0, 0.035, a) * exp(-a * 2.6);
        vec3 color = a < 0.35 ? mix(TextureMat[0].rgb, TextureMat[1].rgb, a / 0.35) : mix(TextureMat[1].rgb, TextureMat[2].rgb, (a - 0.35) / 0.65);
        sum += color * density * body;
        norm += body;
    }
    sum *= 4.4 / max(norm, 0.001) * ColorModulator.y * horizon;
    sum = 1.0 - exp(-sum * 1.25);
    sum += (aurora_hash(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(max(sum, 0.0), 1.0);
}
