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
    bool dark = dot(tint, vec3(0.2126, 0.7152, 0.0722)) < 0.5;
    vec3 c = mix(tone(texture(Sampler0, uv).rgb, dark), tint, vColor.a);
    float highlight = floor(vParams.z) / 100.0;
    float grain = fract(vParams.z);
    c += (aurora_hash(gl_FragCoord.xy) - 0.5) * 0.035 * grain;
    // One-pixel inner rim, brightest along the top edge as if lit from above.
    float rim = clamp(1.0 - abs(d + px) / px, 0.0, 1.0);
    float lift = mix(0.35, 1.0, clamp(0.5 - 0.5 * vLocal.y / max(vHalf.y, 1.0), 0.0, 1.0));
    c += rim * lift * highlight * (dark ? 0.16 : 0.35);
    fragColor = vec4(c, a);
}
