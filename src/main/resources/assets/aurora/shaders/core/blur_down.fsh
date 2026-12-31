#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

// Dual-filter downsample: centre plus four diagonal bilinear taps.
void main() {
    vec2 o = ColorModulator.x * 0.5 / vec2(textureSize(InSampler, 0)) * 2.0;
    vec3 c = texture(InSampler, texCoord).rgb * 4.0;
    c += texture(InSampler, texCoord - o).rgb;
    c += texture(InSampler, texCoord + o).rgb;
    c += texture(InSampler, texCoord + vec2(o.x, -o.y)).rgb;
    c += texture(InSampler, texCoord - vec2(o.x, -o.y)).rgb;
    fragColor = vec4(c / 8.0, 1.0);
}
