#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

// Dual-filter upsample: eight taps on a tent around the destination pixel.
void main() {
    vec2 h = ColorModulator.x * 0.5 / vec2(textureSize(InSampler, 0));
    vec3 c = texture(InSampler, texCoord + vec2(-h.x * 2.0, 0.0)).rgb;
    c += texture(InSampler, texCoord + vec2(-h.x, h.y)).rgb * 2.0;
    c += texture(InSampler, texCoord + vec2(0.0, h.y * 2.0)).rgb;
    c += texture(InSampler, texCoord + h).rgb * 2.0;
    c += texture(InSampler, texCoord + vec2(h.x * 2.0, 0.0)).rgb;
    c += texture(InSampler, texCoord + vec2(h.x, -h.y)).rgb * 2.0;
    c += texture(InSampler, texCoord + vec2(0.0, -h.y * 2.0)).rgb;
    c += texture(InSampler, texCoord - h).rgb * 2.0;
    fragColor = vec4(c / 12.0, 1.0);
}
