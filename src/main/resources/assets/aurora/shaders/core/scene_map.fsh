#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <aurora:sdf.glsl>
#include <aurora:noise.glsl>

// Builds one menu landscape as a map of block columns, once per scene. Every column holds solid ground up to R and one
// floating piece from B to G (a tree crown, a bridge, an island). A packs ground material * 16 + upper material.
// ColorModulator: x scene, y season (0 winter, 1 spring, 2 summer, 3 autumn).

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

const float WATER = 40.0;
int scene, season;

float ridged(vec2 p) {
    float sum = 0.0, amp = 0.55, carry = 1.0;
    for (int i = 0; i < 5; i++) {
        float n = 1.0 - abs(aurora_noise2(p) * 2.0 - 1.0);
        n *= n * carry;
        carry = clamp(n * 1.6, 0.0, 1.0);
        sum += n * amp;
        amp *= 0.48;
        p = p * 2.07 + vec2(19.0, -7.0);
    }
    return sum;
}

float valley(vec2 p) {
    float axis = 512.0 + 36.0 * sin(p.y * 0.008);
    float side = abs(p.x - axis);
    float walls = smoothstep(84.0, 330.0, side) * smoothstep(250.0, 420.0, p.y + side * 0.35);
    float head = smoothstep(560.0, 800.0, p.y);
    float rock = ridged(p * 0.0052 + 3.0);
    float h = 43.0 + aurora_fbm2(p * 0.03) * 7.0 + max(walls, head) * (18.0 + 165.0 * rock) + 14.0 * smoothstep(40.0, 160.0, side) * aurora_fbm2(p * 0.011);
    vec2 q = (p - vec2(axis + 8.0, 392.0)) / vec2(92.0, 142.0);
    float lake = length(q) + (aurora_fbm2(p * 0.022) - 0.5) * 0.7;
    return mix(30.0, h, smoothstep(0.78, 1.12, lake));
}

float forest(vec2 p) {
    float path = abs(p.x - 512.0 - 14.0 * sin(p.y * 0.022));
    return 41.0 + 0.7 + aurora_fbm2(p * 0.02) * 9.0 * smoothstep(2.0, 34.0, path) + smoothstep(420.0, 760.0, p.y) * ridged(p * 0.006) * 130.0;
}

float ground(vec2 p) {
    return floor(scene == 1 ? forest(p) : valley(scene == 5 ? vec2(1024.0 - p.x, p.y + 40.0) : p));
}

bool cabin(vec2 p, vec2 at, float turn, out float top) {
    vec2 q = p - at;
    if (turn > 0.5) q = q.yx;
    if (abs(q.x) > 4.5 || abs(q.y) > 6.5) return false;
    float base = max(ground(at), WATER + 1.0);
    top = base + 4.0 + floor(4.6 - abs(q.x));
    if (length(q - vec2(2.0, 4.0)) < 0.9) top += 3.0; // chimney
    return true;
}

vec4 pack(float top, vec2 slab, int groundCode, int slabCode) {
    return vec4(top, slab.y, slab.x, float(groundCode * 16 + slabCode)) / 255.0;
}

vec4 land(vec2 p) {
    float h = ground(p);
    float slope = max(abs(ground(p + vec2(3, 0)) - ground(p - vec2(3, 0))), abs(ground(p + vec2(0, 3)) - ground(p - vec2(0, 3)))) / 6.0;
    float line = (season == 0 ? 30.0 : season == 1 ? 104.0 : 122.0) + (aurora_noise2(p * 0.05) - 0.5) * 26.0;
    int code = slope > 1.35 + aurora_noise2(p * 0.2) * 0.4 ? 2 : h > line ? 1 : h < WATER + 2.0 && scene != 1 ? 3 : 0;
    if (scene == 1 && abs(p.x - 512.0 - 14.0 * sin(p.y * 0.022)) < 2.6 + aurora_noise2(p * 0.4) * 1.2) code = season == 0 ? 1 : 10;
    float top;
    if (scene != 1) {
        vec2 spots[4] = vec2[4](vec2(608.5, 372.5), vec2(622.5, 398.5), vec2(597.5, 420.5), vec2(634.5, 356.5));
        for (int i = 0; i < 4; i++) {
            if (scene == 5 && i > 1) break;
            vec2 at = scene == 5 ? spots[i] + vec2(-196.0, 20.0) : spots[i];
            if (cabin(p, at, float(i % 2), top)) return pack(top, vec2(0.0), 4, 0);
        }
    } else {
        // Lantern posts along the path.
        float cell = floor(p.y / 22.0);
        float z = cell * 22.0 + 11.5, side = mod(cell, 2.0) * 2.0 - 1.0;
        float x = floor(512.0 + 14.0 * sin(z * 0.022) + side * 5.0) + 0.5;
        if (abs(p.x - x) < 0.6 && abs(p.y - z) < 0.6) return pack(ground(p) + 4.0, vec2(0.0), 11, 0);
    }
    // Trees: one candidate per cell, looked up from the neighbouring cells it can reach into.
    vec2 slab = vec2(0.0);
    int slabCode = 0;
    float cell = scene == 1 ? 9.0 : 8.0;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec2 c = floor(p / cell) + vec2(i, j);
        vec2 at = (c + 0.2 + 0.6 * vec2(aurora_hash(c + 3.0), aurora_hash(c + 71.0))) * cell;
        at = floor(at) + 0.5;
        float dense = scene == 1 ? 0.86 : smoothstep(0.38, 0.62, aurora_noise2(at * 0.018 + 5.0)) * 0.9;
        if (aurora_hash(c + 131.0) > dense) continue;
        if (scene == 1 && abs(at.x - 512.0 - 14.0 * sin(at.y * 0.022)) < 8.0) continue;
        if (scene != 1 && (length(at - vec2(612.0, 388.0)) < 38.0 || length(at - vec2(512.0, 214.0)) < 30.0)) continue;
        float g = ground(at);
        if (g < WATER + 1.5 || g > 124.0 || abs(ground(at + vec2(3, 0)) - g) > 7.0 || abs(ground(at + vec2(0, 3)) - g) > 7.0) continue;
        float grow = aurora_hash(c + 211.0);
        float kind = aurora_hash(c + 301.0);
        bool round_ = season != 0 && scene != 1 && kind > (season == 3 ? 0.35 : 0.55) && g < 80.0;
        float r = length(p - at);
        if (round_) {
            float R = 2.7 + 1.6 * grow, mid = g + 5.0 + 3.0 * grow;
            if (r < 0.6) {
                slab = vec2(g, mid + R * 0.85);
                slabCode = 7;
            } else if (r < R && slabCode != 7) {
                float half_ = sqrt(1.0 - r * r / (R * R)) * R * 0.85;
                slab = vec2(floor(mid - half_ * 0.7), ceil(mid + half_));
                slabCode = season == 3 ? 3 : season == 1 ? 4 : 9;
            }
        } else {
            float tall = (scene == 1 ? 15.0 + 13.0 * grow : 9.0 + 9.0 * grow), R = 2.2 + tall * 0.12;
            if (r < R) {
                float reach = 1.0 - r / R;
                float crown = floor(g + 2.0 + (tall - 1.0) * min(1.0, reach * 1.22));
                if (crown > slab.y) {
                    slab = vec2(r < 0.6 ? g : g + 2.0 + floor(aurora_hash(p) * 1.6), max(crown, g + 3.0));
                    slabCode = season == 0 ? 2 : 1;
                }
            }
        }
    }
    if (slab.x > 0.0 && slab.x < h) slab.x = h;
    return pack(h, slab, code, slabCode);
}

vec4 city(vec2 p) {
    vec2 grid = vec2(34.0, 40.0);
    vec2 q = p - vec2(512.0 - 17.0, 0.0);
    vec2 id = floor(q / grid), f = q - id * grid;
    float avenue = abs(p.x - 512.0);
    float seed = aurora_hash(id + 9.0);
    float street = avenue < 11.0 ? 1.0 : 0.0;
    // The middle column of blocks is the avenue itself; everything else is towers with lanes between.
    if (street > 0.5 || f.y < 5.0 || (f.x < 3.0 && avenue > 24.0)) {
        float bridge = street > 0.5 && id.y > 7.5 && mod(id.y, 3.0) == 1.0 && f.y > 18.0 && f.y < 24.0 ? 1.0 : 0.0;
        float level = 26.0 + floor(aurora_hash(vec2(id.y, 4.0)) * 34.0);
        return pack(8.0, bridge > 0.5 ? vec2(level, level + 4.0) : vec2(0.0), 7, bridge > 0.5 ? 5 : 0);
    }
    vec2 lot = floor((p - vec2(512.0, 0.0)) / vec2(17.0, 20.0));
    float tall = mix(34.0, 150.0, pow(aurora_hash(lot + 21.0), 1.7)) * mix(1.0, 1.45, smoothstep(400.0, 720.0, p.y)) * (avenue < 30.0 ? 0.72 : 1.0);
    if (p.y > 560.0 && aurora_hash(lot + 77.0) > 0.86) tall = 235.0;
    vec2 e = abs(fract((p - vec2(512.0, 0.0)) / vec2(17.0, 20.0)) - 0.5) * 2.0;
    float inset = max(e.x, e.y);
    float h = inset < 0.32 ? tall * 1.12 : inset < 0.66 ? tall : tall * mix(0.55, 0.95, aurora_hash(lot + 45.0));
    if (inset < 0.07) h += 14.0;
    return pack(min(floor(h) + 8.0, 250.0), vec2(0.0), seed > 0.5 ? 5 : 6, 0);
}

vec4 islands(vec2 p) {
    bool end = scene == 6;
    vec2 slab = vec2(0.0);
    float split = 0.0;
    int code = end ? 8 : season == 0 ? 1 : 0, upper = 12;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec2 c = floor(p / 128.0) + vec2(i, j);
        vec2 at = (c + 0.25 + 0.5 * vec2(aurora_hash(c + 8.0), aurora_hash(c + 90.0))) * 128.0;
        float grow = aurora_hash(c + 40.0), radius = mix(16.0, 60.0, grow * grow);
        float level = 80.0 + 74.0 * aurora_hash(c + 61.0);
        if (c == vec2(4.0, 3.0)) {
            at = vec2(556.0, 455.0);
            radius = 62.0;
            level = 96.0;
        }
        if (abs(at.x - 512.0) < 150.0 && at.y < 380.0 && radius < 61.9) continue; // open view from the camera
        float d = length((p - at) * vec2(1.0, 1.15)) / radius + (aurora_fbm2(p * 0.06) - 0.5) * 0.55;
        if (d > 1.0) continue;
        float top = floor(level + 5.0 * aurora_fbm2(p * 0.045) * (1.0 - d) * 2.4 + (radius > 40.0 ? 26.0 * ridged(p * 0.022) * smoothstep(0.75, 0.1, d) : 0.0));
        float below = floor(level - radius * (0.25 + 1.15 * pow(1.0 - d, 1.3)) * (0.55 + 0.9 * aurora_noise2(p * 0.13)));
        if (top <= slab.y) continue;
        slab = vec2(max(below, 4.0), top);
        split = top;
        if (d < 0.8) for (int n = -1; n <= 1; n++) for (int m = -1; m <= 1; m++) {
            vec2 k = floor(p / 8.0) + vec2(m, n);
            vec2 t = floor((k + 0.25 + 0.5 * vec2(aurora_hash(k), aurora_hash(k + 33.0))) * 8.0) + 0.5;
            float want = aurora_hash(k + 55.0), r = length(p - t);
            if (end) {
                if (want > 0.80 && r < 0.6) slab.y = max(slab.y, top + 4.0 + floor(want * 9.0));
                if (want > 0.985 && r < 3.4 && radius > 40.0) {
                    slab.y = max(slab.y, top + 30.0 + floor(aurora_hash(k + 2.0) * 26.0));
                    upper = 13;
                }
            } else if (want > 0.45 && r < 3.6) {
                float tall = 8.0 + 8.0 * want;
                slab.y = max(slab.y, floor(top + 1.0 + tall * (1.0 - r / 3.6)));
            }
        }
        if (!end && d > 0.86 && radius > 40.0 && aurora_noise1(p.x * 0.35 + level) > 0.78 && p.y < at.y) {
            slab.x = 4.0; // a stream falling off the edge
            upper = 8;
        }
        if (end && upper != 13) upper = 6;
    }
    return pack(split, slab, code, slab.y > 0.0 ? upper : 0);
}

void main() {
    scene = int(ColorModulator.x + 0.5);
    season = int(ColorModulator.y + 0.5);
    vec2 p = floor(gl_FragCoord.xy) + 0.5;
    fragColor = scene == 2 ? city(p) : scene == 3 || scene == 6 ? islands(p) : land(p);
}
