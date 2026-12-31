#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
#include <aurora:sdf.glsl>

uniform sampler2D Sampler0; // wide blur of the scene behind the interface
uniform sampler2D Sampler1; // narrow blur, used while the full-screen backdrop ramps in

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vLocal;
layout(location = 2) flat in vec2 vHalf;
layout(location = 3) flat in vec4 vRadii;
layout(location = 4) flat in vec3 vParams;

layout(location = 0) out vec4 fragColor;

// Press the backdrop into a narrow tonal band so text contrast does not depend on what is behind the panel.
vec3 tone(vec3 c, bool dark) {
    c = dark ? (c - 0.5) * 0.6 + 0.35 : (c - 0.5) * 0.55 + 0.7;
    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
    return max(mix(vec3(l), c, 1.25), 0.0);
}

void main() {
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    float amount = vParams.y;
    vec3 tint = vColor.rgb;
    if (int(vParams.x + 0.5) == 5) { // full-screen backdrop, amount = transition progress
        vec3 blurred = mix(texture(Sampler1, uv).rgb, texture(Sampler0, uv).rgb, smoothstep(0.25, 1.0, amount));
        fragColor = vec4(mix(blurred, tint, vColor.a * amount), smoothstep(0.0, 0.4, amount));
        return;
    }
    float px = aurora_pixel(vLocal);
    float d = aurora_box(vLocal, vHalf, vRadii);
    float a = aurora_coverage(d, px) * amount;
    if (a <= 0.002) {
        discard;
    }
    // Material, packed by Draw.glass: grain, highlight, refraction, clarity.
    int bits = int(vParams.z + 0.5);
    float grain = float(bits & 63) / 63.0, highlight = float((bits >> 6) & 63) / 63.0;
    float bend = float((bits >> 12) & 63) / 63.0, clarity = float((bits >> 18) & 31) / 31.0;
    bool dark = dot(tint, vec3(0.2126, 0.7152, 0.0722)) < 0.5;

    // Outward direction of the nearest edge, from the distance field itself.
    vec2 e = vec2(px, 0.0);
    vec2 slope = vec2(aurora_box(vLocal + e.xy, vHalf, vRadii) - aurora_box(vLocal - e.xy, vHalf, vRadii),
        aurora_box(vLocal + e.yx, vHalf, vRadii) - aurora_box(vLocal - e.yx, vHalf, vRadii));
    vec2 n = slope / max(length(slope), 1e-4);
    vec3 behind;
    float lens = 0.0;
    if (bend > 0.0) {
        // A bevel of constant width, thicker towards the rim, looks inwards like the edge of a lens.
        float width = min(9.0, min(vHalf.x, vHalf.y) * 0.55);
        lens = clamp(1.0 + d / width, 0.0, 1.0);
        float shift = lens * lens * lens * bend * width * 2.6 / px;
        vec2 step_ = vec2(-n.x, n.y) * shift / ScreenSize;
        vec2 fringe = step_ * 0.10;
        behind = mix(texture(Sampler0, uv + step_).rgb, vec3(texture(Sampler1, uv + step_ - fringe).r, texture(Sampler1, uv + step_).g, texture(Sampler1, uv + step_ + fringe).b), clarity);
    } else {
        behind = texture(Sampler0, uv).rgb;
        if (clarity > 0.0) {
            behind = mix(behind, texture(Sampler1, uv).rgb, clarity);
        }
    }
    vec3 c = mix(mix(tone(behind, dark), behind, clarity * 0.35), tint, vColor.a * (1.0 - 0.45 * lens * bend));
    c += (aurora_hash(gl_FragCoord.xy) - 0.5) * 0.035 * grain;

    // One-pixel rim lit from the upper left, answered faintly at the lower right.
    float rim = clamp(1.0 - abs(d + px) / px, 0.0, 1.0);
    float facing = dot(n, normalize(vec2(-0.45, -0.9)));
    float lit = 0.32 + 0.68 * smoothstep(-0.1, 1.0, facing) + 0.30 * smoothstep(0.3, 1.0, -facing) * (0.4 + bend);
    c += rim * lit * highlight * (dark ? 0.17 : 0.35) * (1.0 + 0.9 * bend);
    // Light pooling in the bevel, and a soft sheen under the top edge.
    c += lens * lens * bend * highlight * (0.05 + 0.10 * max(facing, 0.0));
    float sheen = exp(-max(-d, 0.0) * 0.16) * max(-n.y, 0.0);
    c += sheen * highlight * (dark ? 0.022 : 0.05);
    fragColor = vec4(c, a);
}
