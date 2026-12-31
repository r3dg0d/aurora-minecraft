#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <aurora:sdf.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

// ColorModulator: bloom, contrast, vibrance, vignette

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec3 c = texelFetch(Sampler0, ivec2(gl_FragCoord.xy), 0).rgb;
    vec3 glow = ColorModulator.x > 0.0 ? texture(Sampler1, texCoord).rgb * ColorModulator.x * 1.1 : vec3(0.0);
    c = 1.0 - (1.0 - c) * (1.0 - min(glow, 1.0));
    // Gentle S-curve that leaves black, white and mid grey where they are.
    vec3 curve = c * c * (3.0 - 2.0 * c);
    c = mix(c, curve, ColorModulator.y * 0.55);
    float luma = dot(c, vec3(0.2126, 0.7152, 0.0722));
    float saturation = max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b));
    c = mix(vec3(luma), c, 1.0 + ColorModulator.z * 0.6 * (1.0 - saturation));
    // Cool shadows, warm lights, both barely there.
    c += ColorModulator.y * mix(vec3(-0.006, 0.000, 0.012), vec3(0.012, 0.004, -0.010), smoothstep(0.1, 0.8, luma));
    vec2 v = texCoord - 0.5;
    c *= 1.0 - ColorModulator.w * smoothstep(0.18, 0.62, dot(v, v) * 1.25);
    c += (aurora_hash(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
