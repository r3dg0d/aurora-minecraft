#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
#define READ_SHADOW
#include "/lib/sky.glsl"
#include "/lib/shadow.glsl"
uniform sampler2D colortex0, depthtex0;
uniform float blindness, darknessFactor;
in vec2 uv;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

// Distance haze, light shafts and the view through water, lava or snow.
void main() {
    vec3 c = texture(colortex0, uv).rgb;
    float depth = texture(depthtex0, uv).r, jitter = dither(gl_FragCoord.xy);
    vec3 player = playerFromView(viewFromDepth(uv, depth));
    float dist = length(player);
    vec3 dir = player / dist, sun = sunDir();
    bool sky = depth >= 1.0;
    float open = clamp(float(eyeBrightnessSmooth.y) / 240.0, 0.0, 1.0);

    if (isEyeInWater == 1) {
        vec3 haze = (directLight(sun) * 0.035 + skyAmbient(sun) * 0.10) * vec3(0.10, 0.52, 0.72) * (0.1 + 0.9 * open) + vec3(0.0008, 0.0030, 0.0045);
        vec3 pass = exp(-min(dist, far) * vec3(0.115, 0.042, 0.032));
        c = c * pass + haze * (1.0 - pass);
    } else if (isEyeInWater > 1) {
        c = mix(c, toLinear(fogColor) * (isEyeInWater == 2 ? 2.2 : 0.8), 1.0 - exp(-dist * 1.3));
    } else {
#if defined NETHER
        c = mix(c, mix(toLinear(fogColor), vec3(luma(toLinear(fogColor))), 0.25) * 1.2, 1.0 - exp(-pow(dist / min(far, 190.0), 1.5) * 1.5));
#elif defined END
        if (!sky) c = mix(c, vec3(0.030, 0.016, 0.050), 1.0 - exp(-pow(dist / far, 2.5) * 1.8));
#else
        if (!sky) {
            float haze = 1.0 - exp(-dist * mix(0.00055, 0.0035, rainStrength));
            float border = smoothstep(0.72, 1.0, length(player.xz) / far);
            vec3 air = atmosphere(normalize(vec3(dir.x, max(dir.y, 0.02), dir.z)), sun);
            c = mix(c, air * mix(0.25, 1.0, open), max(haze * (0.15 + 0.85 * open), border));
        }
#endif
    }
#if SHAFT_STEPS > 0 && defined SHADOWS && !defined NETHER && !defined END
    float reach = min(dist, shadowDistance * 0.8), lit = 0.0;
    for (int i = 0; i < SHAFT_STEPS; i++) {
        vec3 s = bendShadow(shadowSpace(dir * reach * (float(i) + jitter) / float(SHAFT_STEPS))) * 0.5 + 0.5;
        lit += step(s.z, texture(shadowtex1, s.xy).r);
    }
    float cosine = dot(dir, lightDir());
    float phase = 0.10 + 0.9 * pow(max(cosine, 0.0), 6.0);
    // Strongest while the light is low; under a high sun shafts only show in half-open places and water.
    float season = isEyeInWater == 1 ? 2.2 : mix(1.0, 0.18, smoothstep(0.12, 0.55, abs(sun.y)) * open);
    c += directLight(sun) * (isEyeInWater == 1 ? vec3(0.25, 0.75, 0.90) : vec3(1.0)) * lit / float(SHAFT_STEPS) * (1.0 - exp(-reach * 0.0085)) * phase * season * 0.30 * SHAFT_STRENGTH;
#endif
    c *= mix(1.0, exp(-dist * 0.9), max(blindness, darknessFactor * 0.6));
    color = vec4(max(c, 0.0), 1.0);
}
#endif
