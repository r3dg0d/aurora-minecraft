#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <aurora:sdf.glsl>

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vLocal;
layout(location = 2) flat in vec2 vHalf;
layout(location = 3) flat in vec4 vRadii;
layout(location = 4) flat in vec3 vParams;

layout(location = 0) out vec4 fragColor;

const float TAU = 6.28318530718;

void main() {
    int mode = int(vParams.x + 0.5);
    float amount = vParams.y;
    float width = vParams.z;
    float px = aurora_pixel(vLocal);
    float a;
    if (mode == 0) { // fill
        a = aurora_coverage(aurora_box(vLocal, vHalf, vRadii), px);
    } else if (mode == 1) { // inner stroke
        float d = aurora_box(vLocal, vHalf, vRadii);
        a = aurora_coverage(d, px) * (1.0 - aurora_coverage(d + width, px));
    } else if (mode == 2) { // soft shadow, width = blur extent; hollow under the caster is handled by draw order
        float d = aurora_box(vLocal, vHalf, vRadii);
        float t = clamp(0.5 - d / (2.0 * width), 0.0, 1.0);
        a = t * t * (3.0 - 2.0 * t);
    } else if (mode == 6) { // pool of light inside the box; amount and width carry its centre and reach
        vec2 at = (vec2(amount, floor(width) / 1000.0) * 2.0 - 1.0) * vHalf * 2.0;
        float reach = fract(width) * 512.0;
        float near = clamp(1.0 - length(vLocal - at) / reach, 0.0, 1.0);
        a = aurora_coverage(aurora_box(vLocal, vHalf, vRadii), px) * near * near * (3.0 - 2.0 * near);
    } else if (mode == 7) { // flowing ribbon, amount = energy, width = phase
        float x = vLocal.x / vHalf.x, ends = (1.0 - x * x) * (1.0 - x * x), y = vLocal.y / vHalf.y;
        a = 0.0;
        for (int i = 0; i < 3; i++) {
            float fi = float(i), k = 2.4 + fi * 0.9;
            float wave = (sin(x * k + width * (1.1 + fi * 0.35) + fi * 2.1) * 0.62 + sin(x * k * 2.3 - width * (0.8 + fi * 0.2) + fi) * 0.30) * ends * (0.22 + 0.74 * amount) * (1.0 - fi * 0.24);
            float off = abs(y - wave) * vHalf.y;
            float line = clamp(1.45 - off / (0.80 + fi * 0.10), 0.0, 1.0);
            a = max(a, (line + exp(-off * 0.45) * 0.34) * (0.95 - fi * 0.28));
        }
        a *= smoothstep(1.0, 0.55, abs(x));
    } else if (mode == 8) { // shade falling into a recess, deepest under the upper edge
        float d = aurora_box(vLocal, vHalf, vRadii), lower = aurora_box(vLocal - vec2(0.0, width * 0.45), vHalf, vRadii);
        a = aurora_coverage(d, px) * smoothstep(-width, width * 0.3, lower);
    } else { // ring progress, amount = fraction, width = thickness
        float radius = vHalf.x - width * 0.5;
        float ang = fract(atan(vLocal.x, -vLocal.y) / TAU + 1.0);
        float ring = abs(length(vLocal) - radius) - width * 0.5;
        float end = amount * TAU;
        vec2 capA = vec2(0.0, -radius);
        vec2 capB = vec2(sin(end), -cos(end)) * radius;
        float caps = min(length(vLocal - capA), length(vLocal - capB)) - width * 0.5;
        float arc = ang <= amount ? ring : caps;
        a = amount <= 0.0 ? 0.0 : aurora_coverage(arc, px);
    }
    vec4 color = vec4(vColor.rgb, vColor.a * a);
    if (color.a <= 0.002) {
        discard;
    }
    fragColor = color * ColorModulator;
}
