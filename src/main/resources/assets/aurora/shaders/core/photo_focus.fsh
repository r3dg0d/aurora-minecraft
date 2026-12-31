#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

// ColorModulator: blur per inverse block, inverse focus distance, projection zz, projection wz
// ModelOffset: widest blur in pixels, 1 when depth is 0..1 in clip space, ring spacing in pixels

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float nearness(vec2 uv) {
    float d = textureLod(Sampler1, uv, 0.0).r;
    if (ModelOffset.y < 0.5) {
        d = d * 2.0 - 1.0;
    }
    return max(d + ColorModulator.z, 1.0e-6) / ColorModulator.w; // one over the distance along the view axis
}

float blurOf(float near) {
    return min(abs(near - ColorModulator.y) * ColorModulator.x, ModelOffset.x);
}

// Lights keep their strength when they spread, which is what makes bright spots bloom into discs.
vec3 expose(vec3 c) {
    vec3 l = c * c;
    return l * (1.0 + 5.0 * pow(max(l.r, max(l.g, l.b)), 6.0));
}

vec3 develop(vec3 l) {
    float peak = max(l.r, max(l.g, l.b));
    // Inverse of expose() for the brightest channel, found by three Newton steps.
    float x = min(peak, 1.0);
    for (int i = 0; i < 4; i++) {
        float p6 = pow(x, 6.0);
        x -= (x * (1.0 + 5.0 * p6) - peak) / (1.0 + 35.0 * p6);
    }
    return sqrt(max(l * (x / max(peak, 1.0e-5)), 0.0));
}

void main() {
    vec2 px = 1.0 / vec2(textureSize(Sampler0, 0));
    float here = nearness(texCoord);
    float own = blurOf(here);
    vec3 sum = expose(textureLod(Sampler0, texCoord, 0.0).rgb);
    float total = 1.0;
    float radius = ModelOffset.z;
    // Golden angle spiral. What lies in front spreads by its own blur; what lies behind cannot spill over something sharper.
    for (float angle = 0.0; radius < ModelOffset.x; angle += 2.39996323) {
        vec2 uv = texCoord + vec2(cos(angle), sin(angle)) * radius * px;
        float near = nearness(uv);
        float size = blurOf(near);
        if (near < here) {
            size = min(size, own * 2.0);
        }
        float covers = smoothstep(radius - 0.5 * ModelOffset.z, radius + 0.5 * ModelOffset.z, size);
        sum += mix(sum / total, expose(textureLod(Sampler0, uv, 0.0).rgb), covers);
        total += 1.0;
        radius += ModelOffset.z * ModelOffset.z / radius;
    }
    fragColor = vec4(develop(sum / total), 1.0);
}
