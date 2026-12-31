#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
#define READ_SHADOW
#define READ_VOXELS
#include "/lib/sky.glsl"
#include "/lib/clouds.glsl"
#include "/lib/shadow.glsl"
#include "/lib/voxel.glsl"
#include "/lib/light.glsl"
uniform sampler2D colortex0, colortex11, depthtex0;
uniform float blindness, darknessFactor;
in vec2 uv;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

#ifdef OVERWORLD
// Fog by height: mist pools in low, damp places at dawn and after rain, and thins out above.
float mist(vec3 world) {
    float low = exp(-max(world.y - 60.0, 0.0) * mix(0.050, 0.018, rainStrength));
    float n = noise3(world * 0.030 + cloudWind() * 0.012);
    return low * smoothstep(0.15, 0.85, n) * 1.5 + 0.10;
}

float mistAmount(vec3 sun) {
    float dawn = exp(-sq((sun.y - 0.05) * 5.0)) * (sun.x > 0.0 ? 1.0 : 0.45), night = smoothstep(0.05, -0.25, sun.y) * 0.45;
    return (0.0007 + 0.0060 * dawn * (0.35 + moistAir) + 0.0032 * night * (0.3 + moistAir) + 0.0010 * moistAir + 0.0080 * max(rainStrength, wetness * 0.35)) * FOG_DENSITY;
}
#endif

void main() {
    vec3 c = texture(colortex0, uv).rgb;
    float depth = texture(depthtex0, uv).r, jitter = dither(gl_FragCoord.xy);
    vec3 player = playerFromView(viewFromDepth(uv, depth));
    float dist = length(player);
    vec3 dir = player / dist, sun = sunDir(), l = lightDir();
    bool sky = depth >= 1.0;
    float open = clamp(float(eyeBrightnessSmooth.y) / 240.0, 0.0, 1.0);
    float cs = dot(dir, l);

    if (isEyeInWater == 1) {
        vec3 extinct = vec3(0.105, 0.036, 0.028);
        float reach = min(dist, 90.0);
#ifdef OVERWORLD
        vec3 ambient = (skyAmbient() * 0.16 + auroraGlow() * 0.2) * (0.06 + 0.94 * open) + directLight() * 0.022 * open, sum = vec3(0.0);
        vec3 body = vec3(0.10, 0.52, 0.66);
#if SHAFT_STEPS > 0
        // Beams from the moving surface.
        float stride = reach / float(SHAFT_STEPS), phase = 0.12 + 0.7 * pow(max(cs, 0.0), 5.0);
        for (int i = 0; i < SHAFT_STEPS; i++) {
            float t = (float(i) + jitter) * stride;
            vec3 beam = shadowOnce(dir * t);
            sum += beam * beam * exp(-extinct * t) * stride;
        }
        sum *= directLight() * phase * 0.020 * open * SHAFT_STRENGTH;
#endif
        vec3 pass = exp(-min(dist, far) * extinct);
        c = c * pass + body * (ambient * (1.0 - pass) + sum) + vec3(0.0006, 0.0022, 0.0034) * (1.0 - pass);
#else
        vec3 pass = exp(-dist * extinct);
        c = c * pass + ambientLight(vec3(0, 1, 0), vec2(0.0)) * vec3(0.05, 0.25, 0.32) * (1.0 - pass);
#endif
    } else if (isEyeInWater > 1) {
        c = mix(c, toLinear(fogColor) * (isEyeInWater == 2 ? 2.2 : 0.8), 1.0 - exp(-dist * 1.3));
    } else {
#if defined NETHER
        // Thick warm air, with slow drifting smoke lit from below.
        vec3 air = netherAir();
        float haze = 0.0;
        for (int i = 0; i < 6; i++) {
            float t = min(dist, 110.0) * (float(i) + jitter) / 6.0;
            vec3 w = cameraPosition + dir * t;
            haze += smoothstep(0.35, 0.8, noise3(w * 0.055 + vec3(0.0, -frameTimeCounter * 0.05, frameTimeCounter * 0.03))) * exp(-max(w.y - 34.0, 0.0) * 0.012);
        }
        haze *= min(dist, 110.0) / 6.0 * 0.011 * FOG_DENSITY;
        c = mix(c, air * (1.0 + 0.5 * smoothstep(0.2, -0.6, dir.y)), 1.0 - exp(-haze - pow(dist / min(far, 210.0), 1.6) * 1.3));
#elif defined END
        if (!sky) c = mix(c, vec3(0.026, 0.014, 0.046), 1.0 - exp(-pow(dist / far, 2.2) * 1.7));
        // A thin violet mist lies over the void.
        float low = 0.0;
        for (int i = 0; i < 6; i++) {
            float t = min(dist, 160.0) * (float(i) + jitter) / 6.0;
            vec3 w = cameraPosition + dir * t;
            low += exp(-abs(w.y - 44.0) * 0.10) * smoothstep(0.3, 0.8, noise3(w * 0.035 + frameTimeCounter * 0.02));
        }
        c += vec3(0.070, 0.036, 0.130) * low * min(dist, 160.0) / 6.0 * 0.010 * FOG_DENSITY;
#else
        vec3 level = normalize(vec3(dir.x, max(dir.y, 0.015), dir.z));
        vec3 air = atmosphere(level, sun);
        if (!sky) { // aerial perspective, and the edge of the loaded world melting into it
            float haze = 1.0 - exp(-dist * 0.00060 * FOG_DENSITY);
            float border = smoothstep(0.74, 1.0, length(player.xz) / far);
            c = mix(c, air * mix(0.15, 1.0, open), haze * (0.10 + 0.90 * open));
            vec3 beyond = atmosphere(dir, sun);
#if CLOUD_STEPS > 0
            vec4 cloud = texture(colortex11, uv);
            beyond = beyond * cloud.a + cloud.rgb;
#endif
            c = mix(c, beyond, border);
        }
        float amount = mistAmount(sun), reach = min(dist, 220.0);
        vec3 sum = vec3(0.0);
        float through = 1.0;
        vec3 direct = directLight(), ambient = skyAmbient() * 0.55 + auroraGlow() * 1.3 + vec3(0.6, 0.75, 1.0) * lightningBoltPosition.w * 0.25;
        float phase = 0.055 + 0.62 * pow(max(cs, 0.0), 9.0) + 0.16 * pow(max(cs, 0.0), 2.0);
#if SHAFT_STEPS > 0
        // Denser air makes shafts; a floor keeps them faintly visible on clear days with a low sun.
        float shaft = amount + 0.0018 * smoothstep(0.55, 0.12, abs(sun.y)) * SHAFT_STRENGTH + 0.0016 * (1.0 - open);
        float stride = reach / float(SHAFT_STEPS);
        float cover = cloudShadow(cameraPosition + dir * reach * 0.4, l);
        for (int i = 0; i < SHAFT_STEPS; i++) {
            float t = (float(i) + jitter) * stride;
            vec3 p = dir * t;
            float d = mist(p + cameraPosition);
            vec3 beam = shadowOnce(p);
            float inside = mix(luma(min(beam, vec3(1.0))), 1.0, open);
            vec3 s = direct * beam * cover * phase * shaft * SHAFT_STRENGTH * 6.0 + ambient * amount * inside;
            float ext = exp(-d * amount * stride);
            sum += through * s * d * stride;
            through *= ext;
        }
#else
        float d = mist(cameraPosition + dir * reach * 0.5) * amount * reach;
        through = exp(-d);
        sum = (ambient * open + direct * phase * 2.0 * open) * (1.0 - through);
#endif
        c = c * through + sum;
#endif
    }
    c *= mix(1.0, exp(-dist * 0.9), max(blindness, darknessFactor * 0.6));
    color = vec4(max(c, 0.0), 1.0);
}
#endif
