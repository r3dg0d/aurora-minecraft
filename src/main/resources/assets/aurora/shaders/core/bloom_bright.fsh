#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

vec3 bright(vec2 uv) {
    vec3 c = texture(InSampler, uv).rgb;
    float peak = max(c.r, max(c.g, c.b));
    float low = min(c.r, min(c.g, c.b));
    // Lamps, lava and sun glints rather than plain daylight sky: bright and either saturated warm or near white.
    float warm = smoothstep(0.0, 0.35, c.r - c.b);
    float knee = smoothstep(0.78 - 0.18 * warm, 1.0, peak);
    float sky = smoothstep(0.02, 0.25, c.b - c.r) * (1.0 - smoothstep(0.80, 0.98, low));
    return c * knee * (1.0 - 0.85 * sky);
}

void main() {
    vec2 px = 1.0 / vec2(textureSize(InSampler, 0));
    // Karis-style weighting keeps single bright pixels from flickering.
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int y = -1; y <= 1; y += 2) {
        for (int x = -1; x <= 1; x += 2) {
            vec3 c = bright(texCoord + vec2(x, y) * px);
            float w = 1.0 / (1.0 + max(c.r, max(c.g, c.b)));
            sum += c * w;
            total += w;
        }
    }
    fragColor = vec4(sum / total, 1.0);
}
