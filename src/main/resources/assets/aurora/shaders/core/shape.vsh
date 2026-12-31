#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

// Position.z carries "mode + 0.5 * amount" and never reaches the depth calculation.
layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;       // offset from the shape centre, GUI units
layout(location = 3) in ivec2 UV1;      // half extents, 1/16 GUI units
layout(location = 4) in ivec2 UV2;      // corner radii, 1/4 GUI units, two bytes per component
layout(location = 5) in float LineWidth; // mode specific

layout(location = 0) out vec4 vColor;
layout(location = 1) out vec2 vLocal;
layout(location = 2) flat out vec2 vHalf;
layout(location = 3) flat out vec4 vRadii;
layout(location = 4) flat out vec3 vParams; // mode, amount, line width

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    float mode = floor(Position.z + 0.001);
    vColor = Color;
    vLocal = UV0;
    vHalf = vec2(UV1) / 16.0;
    vRadii = vec4(UV2.x & 255, (UV2.x >> 8) & 255, UV2.y & 255, (UV2.y >> 8) & 255) / 4.0;
    vParams = vec3(mode, clamp((Position.z - mode) * 2.0, 0.0, 1.0), LineWidth);
}
