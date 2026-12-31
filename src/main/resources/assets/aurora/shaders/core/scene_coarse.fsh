#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

// Highest point of every 16x16 patch, so rays can stride over empty air.
void main() {
    ivec2 at = ivec2(gl_FragCoord.xy) * 16;
    float top = 0.0;
    for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
        vec4 c = texelFetch(InSampler, at + ivec2(x, y), 0);
        top = max(top, max(c.r, c.g));
    }
    fragColor = vec4(top, 0.0, 0.0, 1.0);
}
