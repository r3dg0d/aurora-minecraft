#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <aurora:sdf.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

// ColorModulator: frame width, frame height (fractions of the picture), 1 for black bars
// TextureMat columns: shadow tint + fade; light tint + tone; exposure, contrast, saturation, temperature; bloom, vignette, grain, pixel unit

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(aurora_hash(i), aurora_hash(i + vec2(1.0, 0.0)), f.x), mix(aurora_hash(i + vec2(0.0, 1.0)), aurora_hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    vec4 basic = TextureMat[2];
    vec4 lens = TextureMat[3];
    vec2 inFrame = (texCoord - 0.5) / ColorModulator.xy;
    if (ColorModulator.z > 0.5 && max(abs(inFrame.x), abs(inFrame.y)) > 0.5) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    vec3 c = texelFetch(Sampler0, ivec2(gl_FragCoord.xy), 0).rgb;

    // Light: exposure, white balance and glow work on linear values.
    vec3 l = pow(c, vec3(2.2)) * exp2(basic.x);
    float t = basic.w;
    vec3 balance = vec3(1.0 + 0.28 * t, 1.0 + 0.03 * t, 1.0 - 0.30 * t);
    l *= balance / dot(balance, LUMA);
    if (lens.x > 0.0) {
        vec3 glow = pow(texture(Sampler1, texCoord).rgb, vec3(1.6));
        l += glow * lens.x * 1.5;
    }
    // Highlights pushed past white roll off instead of clipping.
    vec3 over = max(l - 0.7, 0.0);
    vec3 rolled = min(l, 0.7) + 0.3 * (1.0 - exp(-over / 0.3));
    l = mix(l, rolled, clamp(max(basic.x, 0.0) * 2.0 + lens.x, 0.0, 1.0));
    c = pow(clamp(l, 0.0, 1.0), vec3(1.0 / 2.2));

    // Colour: contrast about middle grey, saturation, split tone, lifted blacks.
    if (basic.y >= 0.0) {
        vec3 curve = c * c * (3.0 - 2.0 * c);
        c = mix(c, mix(curve, curve * curve * (3.0 - 2.0 * curve), basic.y * 0.5), basic.y);
    } else {
        c = mix(c, vec3(0.45), -basic.y * 0.55);
    }
    float luma = dot(c, LUMA);
    float chroma = max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b));
    c = mix(vec3(luma), c, basic.z > 0.0 ? 1.0 + basic.z * (1.0 - 0.6 * chroma) : 1.0 + basic.z);
    vec3 tint = mix(TextureMat[0].rgb, TextureMat[1].rgb, smoothstep(0.08, 0.85, luma));
    vec3 toned = c * tint / max(dot(tint, LUMA), 0.05);
    c = mix(c, clamp(toned, 0.0, 1.0), TextureMat[1].w * (1.0 - 0.5 * abs(luma * 2.0 - 1.0)));
    float fade = TextureMat[0].w;
    c = fade + c * (1.0 - fade * 1.4);

    // Film: falloff towards the corners of the frame, then grain that is strongest in the mid tones.
    float corner = dot(inFrame, inFrame);
    c *= 1.0 - lens.y * smoothstep(0.08, 0.56, corner);
    if (lens.z > 0.0) {
        vec2 p = gl_FragCoord.xy / lens.w;
        float g = noise(p * 0.85) + 0.6 * noise(p * 0.41 + 37.0) - 0.8;
        c += g * lens.z * 0.16 * (1.0 - 0.7 * abs(luma * 2.0 - 1.0));
    }
    c += (aurora_hash(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
