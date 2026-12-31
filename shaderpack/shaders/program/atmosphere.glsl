#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
#define BUILD_ATMOSPHERE
#include "/lib/sky.glsl"
in vec2 uv;
/* RENDERTARGETS: 12 */
layout(location = 0) out vec4 map;

// Single scattering through air, haze and ozone around a round planet, with a term for repeated scattering.
const float GROUND = 6360.0, SPACE = 6460.0; // km
const vec3 AIR = vec3(5.8, 13.5, 33.1) * 1e-3, OZONE = vec3(0.65, 1.88, 0.085) * 1e-3;
const float HAZE = 4.0e-3;

float exitDistance(vec3 o, vec3 d, float r) {
    float b = dot(o, d), h = b * b - dot(o, o) + r * r;
    return h < 0.0 ? -1.0 : -b + sqrt(h);
}

bool hitsGround(vec3 o, vec3 d) {
    float b = dot(o, d), h = b * b - dot(o, o) + GROUND * GROUND;
    return h > 0.0 && b < 0.0;
}

vec3 densities(vec3 p) {
    float h = max(length(p) - GROUND, 0.0);
    return vec3(exp(-h / 8.0), exp(-h / 1.2), max(1.0 - abs(h - 25.0) / 15.0, 0.0));
}

vec3 transmission(vec3 o, vec3 d) {
    float len = exitDistance(o, d, SPACE), stride = len / 10.0;
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 10; i++) sum += densities(o + d * (float(i) + 0.5) * stride) * stride;
    return exp(-(AIR * sum.x + HAZE * 1.1 * sum.y + OZONE * sum.z));
}

vec3 scatter(vec3 d, vec3 sun) {
    vec3 o = vec3(0.0, GROUND + 0.15, 0.0);
    float len = exitDistance(o, d, SPACE);
    if (hitsGround(o, d)) { // below the horizon: mirror a little of what is above it
        d.y = -d.y * 0.3;
        d = normalize(d);
        len = exitDistance(o, d, SPACE);
    }
    float cs = dot(d, sun), g = 0.78;
    float rayleigh = 3.0 / (16.0 * PI) * (1.0 + cs * cs);
    float mie = 3.0 / (8.0 * PI) * (1.0 - g * g) * (1.0 + cs * cs) / ((2.0 + g * g) * pow(1.0 + g * g - 2.0 * g * cs, 1.5));
    vec3 sum = vec3(0.0), depth = vec3(0.0);
    float last = 0.0;
    for (int i = 0; i < 20; i++) {
        float t = len * sq((float(i) + 1.0) / 20.0), stride = t - last;
        vec3 p = o + d * (last + stride * 0.5), n = densities(p) * stride;
        last = t;
        depth += n * 0.5;
        vec3 seen = exp(-(AIR * depth.x + HAZE * 1.1 * depth.y + OZONE * depth.z));
        depth += n * 0.5;
        vec3 lit = transmission(p, sun) * smoothstep(-0.10, 0.03, dot(normalize(p), sun) + 0.017 * sqrt(max(length(p) - GROUND, 0.0)));
        vec3 again = exp(-(AIR * 14.0 + OZONE * 10.0) * 1.2) * smoothstep(-0.16, 0.25, sun.y) * 0.075;
        sum += seen * (AIR * n.x * (rayleigh * lit + again) + HAZE * n.y * (mie * lit + again));
    }
    return sum;
}

vec3 whole(vec3 d, vec3 sun) {
    vec3 c = scatter(d, sun) * 13.0;
    c += scatter(d, -sun) * vec3(0.030, 0.043, 0.066) * 0.9 * smoothstep(0.10, -0.12, sun.y);
    c += mix(vec3(0.0045, 0.0062, 0.0125), vec3(0.0013, 0.0023, 0.0068), sqrt(max(d.y, 0.0)));  // airglow
    // Rain flattens everything into grey.
    vec3 grey = vec3(luma(c)) * vec3(0.80, 0.88, 1.0);
    return mix(c, mix(grey, vec3(dayAmount(sun)) * vec3(0.15, 0.17, 0.195), 0.65) * 0.8, rainStrength * 0.92) + vec3(0.0030, 0.0042, 0.0070) * rainStrength;
}

void main() {
    vec3 sun = sunDir();
    ivec2 px = ivec2(gl_FragCoord.xy);
    if (px.y < 4) {
        vec3 o = vec3(0.0, GROUND + 0.15, 0.0), c = vec3(0.0);
        if (px.x == 0) {
            vec3 day = transmission(o, normalize(vec3(sun.x, max(sun.y, 0.004), sun.z))) * 4.1 * smoothstep(-0.010, 0.055, sun.y);
            vec3 night = vec3(0.34, 0.47, 0.80) * 0.115 * smoothstep(0.0, 0.10, -sun.y);
            c = (day + night) * (1.0 - rainStrength * 0.88);
        } else if (px.x == 1) {
            // Average over the upper half of the sky, weighted towards the top.
            for (int i = 0; i < 16; i++) {
                float a = float(i) * 2.39996, y = sqrt((float(i) + 0.5) / 16.0), r = sqrt(1.0 - y * y);
                c += whole(vec3(cos(a) * r, y, sin(a) * r), sun);
            }
            c = c / 16.0 * (1.25 + 0.75 * exp(-sq(sun.y * 6.0)));
            c = mix(c, vec3(luma(c)) * vec3(0.90, 0.97, 1.10), 0.25);
            c += vec3(0.006, 0.009, 0.019) * smoothstep(0.1, -0.1, sun.y);
        } else if (px.x == 2) {
            float s = auroraStrength(sun);
            c = mix(vec3(0.05, 0.42, 0.24), vec3(0.10, 0.28, 0.42), noise1(frameTimeCounter * 0.05)) * s * 0.10 * (0.8 + 0.4 * noise1(frameTimeCounter * 0.35));
        }
        map = vec4(c, 1.0);
        return;
    }
    vec2 q = clamp((gl_FragCoord.xy - vec2(0.5, 4.5)) / (SKY_MAP - vec2(1.0, 5.0)), 0.0, 1.0);
    float az = q.x * PI, el = q.y * 2.0 - 1.0;
    el = sign(el) * el * el * PI * 0.5;
    vec2 s = normalize(sun.xz + 1e-5);
    vec2 h = s * cos(az) + vec2(-s.y, s.x) * sin(az);
    map = vec4(whole(vec3(h.x * cos(el), sin(el), h.y * cos(el)), sun), 1.0);
}
#endif
