#version 330
#extension GL_ARB_separate_shader_objects : require

#include <aurora:sdf.glsl>

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

// Adds the half-resolution aurora to the sky. Four taps smooth its sampling pattern; the dither hides colour steps.
void main() {
    vec2 o = 0.75 / vec2(textureSize(InSampler, 0));
    vec3 c = texture(InSampler, texCoord + o).rgb + texture(InSampler, texCoord - o).rgb
        + texture(InSampler, texCoord + vec2(o.x, -o.y)).rgb + texture(InSampler, texCoord - vec2(o.x, -o.y)).rgb;
    c *= 0.25;
    if (max(c.r, max(c.g, c.b)) <= 0.002) {
        discard;
    }
    fragColor = vec4(max(c + (aurora_hash(gl_FragCoord.xy) - 0.5) / 255.0, 0.0), 1.0);
}
