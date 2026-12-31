#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <aurora:sdf.glsl>
#include <aurora:noise.glsl>

// Lens, weather in front of it, and the fade between scenes.
// ColorModulator: x time, y opacity, z scene, w season. ModelOffset: parallax xy, z depth of field.
// TextureMat columns: accent, secondary, tertiary, base.

uniform sampler2D Sampler0; // scene, alpha = distance
uniform sampler2D Sampler1; // the same, blurred

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    float time = ColorModulator.x, aspect = ScreenSize.x / ScreenSize.y;
    int scene = int(ColorModulator.z + 0.5);
    vec4 sharp = texture(Sampler0, texCoord);
    vec4 soft = texture(Sampler1, texCoord);
    // Soften far scenery a little and the nearest a little more; the middle stays in focus.
    float blur = ModelOffset.z * (0.55 * smoothstep(0.80, 1.0, sharp.a) * step(sharp.a, 0.985) + 0.75 * smoothstep(0.14, 0.03, sharp.a));
    vec3 c = mix(sharp.rgb, soft.rgb, blur);
    vec3 glow = max(soft.rgb - 0.34, 0.0);
    c = 1.0 - (1.0 - c) * (1.0 - min(glow * (scene == 2 ? 0.95 : 0.62), 1.0));
    vec2 p = vec2((texCoord.x - 0.5) * aspect, texCoord.y);
    bool snow = ColorModulator.w < 0.5 && scene != 2 && scene != 4 && scene != 6;
    for (int i = 0; i < 5; i++) {
        float fi = float(i), depth = 1.0 + fi * 0.75;
        if (scene == 4 || scene == 2) {
            // Rain: thin slanted streaks in layers.
            vec2 q = p * vec2(34.0, 2.6) * depth;
            q.x += q.y * 0.55 + ModelOffset.x * 0.8 / depth;
            float column = floor(q.x);
            q.y += time * (5.2 + aurora_hash(vec2(column, fi)) * 2.6);
            float seed = aurora_hash(vec2(column, floor(q.y) + fi * 57.0));
            float streak = step(scene == 2 ? 0.93 : 0.84, seed) * smoothstep(0.5, 0.0, abs(fract(q.x) - 0.5) * 3.2) * smoothstep(0.0, 0.5, fract(q.y)) * smoothstep(1.0, 0.7, fract(q.y));
            c += vec3(0.62, 0.76, 0.88) * streak * 0.085;
            continue;
        }
        float scale = 5.5 * depth;
        vec2 q = p * scale + ModelOffset.xy * vec2(0.55, 0.35) / depth + vec2(fi * 13.0, 0.0);
        q += snow ? vec2(time * 0.16 + 0.35 * sin(time * 0.31 + fi), time * (0.42 + fi * 0.06)) : vec2(time * 0.05, -time * 0.07);
        vec2 id = floor(q), f = fract(q) - 0.5;
        float r = aurora_hash(id + fi * 71.0);
        f -= (vec2(fract(r * 31.3), fract(r * 77.7)) - 0.5) * 0.6 + 0.14 * vec2(sin(time * 0.8 + r * 40.0), cos(time * 0.6 + r * 60.0));
        if (snow) {
            float size = 0.030 + 0.040 * fract(r * 191.0);
            c += vec3(0.82, 0.92, 1.0) * step(0.55, r) * smoothstep(size, size * 0.35, length(f)) * (i == 0 ? 0.30 : 0.42);
        } else if (r > 0.90) {
            // Fireflies near the ground at night, pollen or End motes otherwise.
            vec3 tint = scene == 6 ? vec3(0.75, 0.40, 1.0) : vec3(0.85, 1.0, 0.45);
            float pulse = pow(0.5 + 0.5 * sin(time * (0.7 + r) + r * 300.0), 3.0), low = scene == 6 || scene == 3 ? 1.0 : smoothstep(0.62, 0.15, texCoord.y);
            float d = length(f);
            c += tint * (smoothstep(0.045, 0.012, d) * 0.9 + exp(-d * 15.0) * 0.22) * pulse * low;
        }
    }
    vec2 v = texCoord - 0.5;
    c *= 1.0 - dot(v, v) * 0.50;
    c += (aurora_hash(gl_FragCoord.xy + fract(time) * 61.0) - 0.5) / 255.0 * 1.5;
    fragColor = vec4(mix(TextureMat[3].rgb * 0.5, c, clamp(ColorModulator.y, 0.0, 1.0)), 1.0);
}
