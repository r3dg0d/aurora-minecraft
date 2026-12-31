#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <aurora:sdf.glsl>
#include <aurora:noise.glsl>

// Walks rays through the column map of scene_map.fsh: a landscape of real blocks with moonlight, water and weather.
// ColorModulator: x time (s), y scene, z hour of day, w season. ModelOffset: parallax xy, z aurora strength.
// ModelViewMat[0]: x aurora samples, y ray budget 0..1, z aspect, w lines of the target. TextureMat columns: accent, secondary, tertiary, base.

uniform sampler2D Sampler0; // columns
uniform sampler2D Sampler1; // highest column per 16x16 patch

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

const float WATER = 40.0;
const float PI = 3.14159265;

int scene;
float time, hour, season, rain;
float day, dusk, night;
vec3 key, keyLight, zenith, horizon, ambient, mist;

struct Hit {
    float t;
    vec3 n;
    int code;   // material
    float low;  // foot and head of the piece that was hit
    float high;
    vec2 cell;
};

float pow4(float x) { x *= x; return x * x; }

void setup() {
    scene = int(ColorModulator.y + 0.5);
    time = ColorModulator.x;
    hour = ColorModulator.z;
    season = ColorModulator.w;
    rain = scene == 4 ? 1.0 : 0.0;
    float e = sin((hour - 6.0) / 12.0 * PI);
    day = smoothstep(-0.06, 0.38, e);
    night = 1.0 - smoothstep(-0.22, 0.02, e);
    dusk = (1.0 - smoothstep(0.05, 0.50, abs(e - 0.06))) * (1.0 - night * 0.8);
    float swing = (hour - 12.0) / 12.0;
    vec3 sun = normalize(vec3(0.42 + swing * 0.25, max(e * 0.8, -0.02) + 0.055, 0.92 - day * 0.9));
    vec3 moon = normalize(vec3(0.50, 0.40, 0.90));
    key = night > 0.5 ? moon : sun;
    keyLight = mix(mix(vec3(1.0, 0.42, 0.16) * 3.2, vec3(1.0, 0.92, 0.80) * 3.3, smoothstep(0.10, 0.45, e)), vec3(0.42, 0.60, 1.0) * 0.62, step(0.5, night));
    keyLight *= night > 0.5 ? 1.75 : 1.0;
    keyLight *= mix(1.0, 0.10, rain) * smoothstep(0.02, 0.16, abs(night - 0.5) * 2.0);
    zenith = mix(mix(vec3(0.0045, 0.0085, 0.024), vec3(0.055, 0.075, 0.190), dusk), vec3(0.070, 0.210, 0.560), day * (1.0 - dusk * 0.6));
    horizon = mix(mix(vec3(0.020, 0.044, 0.088), vec3(0.62, 0.235, 0.150), dusk), vec3(0.42, 0.62, 0.90), day * (1.0 - dusk * 0.75));
    ambient = mix(mix(vec3(0.020, 0.032, 0.066), vec3(0.120, 0.105, 0.150), dusk), vec3(0.34, 0.46, 0.68), day);
    mist = mix(horizon, vec3(0.034, 0.072, 0.118), night * 0.7) * mix(1.0, 0.62, dusk);
    // The theme leans on the night air a little, so the picture belongs to the interface in front of it.
    vec3 accent = TextureMat[0].rgb * TextureMat[0].rgb;
    horizon = mix(horizon, accent * dot(horizon, vec3(0.33)) * 1.6, 0.28 * night);
    mist = mix(mist, accent * dot(mist, vec3(0.33)) * 1.6, 0.25 * night);
    if (rain > 0.5) {
        zenith = mix(zenith, vec3(0.055, 0.070, 0.090), 0.8) * mix(1.0, 0.45, night);
        horizon = mix(horizon, vec3(0.150, 0.185, 0.215), 0.8) * mix(1.0, 0.45, night);
        ambient = mix(ambient, vec3(0.16, 0.19, 0.23), 0.6) * mix(1.0, 0.55, night);
        mist = horizon;
    }
    if (scene == 2) {
        zenith = vec3(0.004, 0.012, 0.030);
        horizon = vec3(0.014, 0.080, 0.115);
        ambient = vec3(0.010, 0.042, 0.062);
        mist = vec3(0.012, 0.105, 0.145);
        key = normalize(vec3(0.5, 0.8, 0.3));
        keyLight = vec3(0.10, 0.28, 0.42) * 0.35;
        night = 1.0;
        day = dusk = 0.0;
    } else if (scene == 6) {
        zenith = vec3(0.010, 0.005, 0.026);
        horizon = vec3(0.034, 0.014, 0.066);
        ambient = vec3(0.070, 0.050, 0.115);
        mist = vec3(0.030, 0.014, 0.060);
        key = normalize(vec3(0.45, 0.62, 0.50));
        keyLight = vec3(0.78, 0.62, 1.0) * 0.85;
        night = 1.0;
        day = dusk = 0.0;
    }
}

// ---- rays -------------------------------------------------------------------------------------------------------

bool floating() { return scene == 3 || scene == 6; }

bool trace(vec3 ro, vec3 rd, float far, int budget, out Hit hit) {
    vec3 inv = 1.0 / (abs(rd) + 1e-6) * sign(rd + 1e-9);
    float t = 0.0;
    vec3 n = vec3(0.0, 1.0, 0.0);
    // Enter the map.
    vec2 a = (vec2(1.0) - ro.xz) * inv.xz, b = (vec2(1023.0) - ro.xz) * inv.xz;
    vec2 near = min(a, b), exit = max(a, b);
    t = max(t, max(near.x, near.y));
    far = min(far, min(exit.x, exit.y));
    if (t >= far) return false;
    vec2 up = step(vec2(0.0), rd.xz);
    for (int i = 0; i < budget; i++) {
        if (t >= far) return false;
        vec3 p = ro + rd * (t + 0.0015);
        if (rd.y > 0.0 && p.y > 252.0) return false;
        if (rd.y < 0.0 && p.y < 0.0) return false;
        vec2 patch_ = floor(p.xz / 16.0);
        float peak = texelFetch(Sampler1, ivec2(patch_), 0).r * 255.0;
        vec2 side = ((patch_ + up) * 16.0 - ro.xz) * inv.xz;
        float leave = min(side.x, side.y);
        if (min(p.y, ro.y + rd.y * leave) > peak) {
            t = max(leave, t + 0.001);
            n = side.x < side.y ? vec3(-sign(rd.x), 0.0, 0.0) : vec3(0.0, 0.0, -sign(rd.z));
            continue;
        }
        vec2 cell = floor(p.xz);
        vec4 c = floor(texelFetch(Sampler0, ivec2(cell), 0) * 255.0 + 0.5);
        side = (cell + up - ro.xz) * inv.xz;
        leave = min(side.x, side.y);
        float y0 = ro.y + rd.y * t, y1 = ro.y + rd.y * leave;
        int mats = int(c.a);
        float best = 1e9;
        if (!floating() && min(y0, y1) < c.r) {
            bool top = y0 >= c.r;
            best = top ? (c.r - ro.y) * inv.y : t;
            hit = Hit(best, top ? vec3(0.0, 1.0, 0.0) : n, mats / 16, 0.0, c.r, cell);
        }
        if (c.g > c.b && max(y0, y1) > c.b && min(y0, y1) < c.g) {
            float at = y0 >= c.g ? (c.g - ro.y) * inv.y : y0 <= c.b ? (c.b - ro.y) * inv.y : t;
            if (at < best) {
                best = at;
                int upper = mats % 16;
                vec3 face = y0 >= c.g ? vec3(0.0, 1.0, 0.0) : y0 <= c.b ? vec3(0.0, -1.0, 0.0) : n;
                float py = ro.y + rd.y * at;
                bool crown = floating() && py > c.r + 0.001;
                int code = floating() ? (crown ? (upper == 12 ? 32 + (season < 0.5 ? 2 : 1) : 32 + upper) : upper == 8 ? 40 : mats / 16) : 32 + upper;
                hit = Hit(at, face, code, c.b, crown || !floating() ? c.g : c.r, cell);
            }
        }
        if (best < 1e8) return best < far;
        t = max(leave, t + 0.0005);
        n = side.x < side.y ? vec3(-sign(rd.x), 0.0, 0.0) : vec3(0.0, 0.0, -sign(rd.z));
    }
    return false;
}

float columnTop(vec2 cell) {
    vec4 c = texelFetch(Sampler0, ivec2(clamp(cell, 0.0, 1023.0)), 0) * 255.0;
    return floating() ? c.g : max(c.r, c.b < c.r + 1.5 ? c.g : c.r);
}

// Corner shading of a top face, blended over the face the way the game does it.
float occlusion(vec3 p, Hit h) {
    vec2 f = fract(p.xz);
    if (h.n.y > 0.5) {
        float y = h.high + 0.5;
        float w = step(y, columnTop(h.cell + vec2(-1, 0))), e = step(y, columnTop(h.cell + vec2(1, 0)));
        float s = step(y, columnTop(h.cell + vec2(0, -1))), n = step(y, columnTop(h.cell + vec2(0, 1)));
        return 1.0 - 0.52 * clamp(w * (1.0 - f.x) + e * f.x + s * (1.0 - f.y) + n * f.y, 0.0, 1.0);
    }
    if (abs(h.n.y) < 0.5) {
        float foot = columnTop(h.cell + h.n.xz);
        return 0.55 + 0.45 * smoothstep(0.0, 1.6, p.y - foot);
    }
    return 0.5;
}

// ---- materials --------------------------------------------------------------------------------------------------

vec3 neon(float s) {
    return s < 0.26 ? vec3(0.04, 0.95, 0.82) : s < 0.46 ? vec3(0.10, 0.45, 1.0) : s < 0.66 ? vec3(1.0, 0.10, 0.34) : s < 0.86 ? vec3(1.0, 0.52, 0.12) : vec3(0.62, 0.22, 1.0);
}

vec3 material(vec3 p, Hit h, float pixel, out vec3 glow, out float gloss) {
    glow = vec3(0.0);
    gloss = 0.0;
    vec2 face = h.n.y != 0.0 ? p.xz : h.n.x != 0.0 ? p.zy : p.xy;
    face += h.n.xz * 0.0;
    vec2 texel = floor(face * 16.0);
    float fine = clamp(1.5 - pixel * 12.0, 0.0, 1.0), rough = clamp(1.6 - pixel * 3.0, 0.0, 1.0);
    vec3 block = floor(p - h.n * 0.5);
    float speck = (aurora_hash(texel + block.y * 3.0) - 0.5) * fine;
    float patch_ = (aurora_hash(floor(texel / 4.0) + 90.0) - 0.5) * rough;
    float tone = 1.0 + speck * 0.20 + patch_ * 0.12 + (aurora_hash(block.xz + block.y * 17.0) - 0.5) * 0.10;
    float deep = h.high - p.y, fringe = (2.5 + 2.5 * aurora_hash(vec2(texel.x, block.x + block.z))) / 16.0;
    bool top = h.n.y > 0.5;
    vec3 grass = season > 2.5 ? vec3(0.155, 0.150, 0.040) : season > 1.5 ? vec3(0.085, 0.190, 0.032) : vec3(0.095, 0.215, 0.050);
    vec3 dirt = vec3(0.125, 0.074, 0.043), stone = vec3(0.145, 0.150, 0.158), snow = vec3(0.78, 0.86, 0.97);
    stone *= 1.0 - 0.22 * step(0.82, aurora_hash(floor(texel / vec2(5.0, 2.0)) + block.y)) * fine;
    switch (h.code) {
        case 0: return tone * (top || deep < fringe ? grass : deep < 3.0 ? dirt : stone);
        case 1: return tone * (top || deep < fringe + 0.04 ? snow : deep < 2.0 ? mix(dirt, stone, 0.4) : stone);
        case 2: return tone * stone * (top ? 1.15 : 1.0);
        case 3: return tone * (season < 0.5 ? mix(vec3(0.46, 0.44, 0.40), snow, top ? 0.75 : 0.0) : vec3(0.52, 0.44, 0.29));
        case 4: {
            float eave = floor(4.6 - 4.5);
            bool roof = top || deep < 1.0;
            if (roof) return tone * (season < 0.5 && top ? snow : vec3(0.060, 0.050, 0.046));
            float above = p.y - max(floor(columnTop(h.cell + h.n.xz)), WATER);
            vec2 q = vec2(mod(h.n.x != 0.0 ? h.cell.y : h.cell.x, 4.0), floor(above));
            if (q.x == 1.0 && q.y == 1.0) {
                vec2 w = abs(fract(face) - 0.5);
                float bar = step(max(w.x, w.y), 0.42) * step(0.045, min(w.x, w.y));
                glow = vec3(1.0, 0.56, 0.21) * 3.4 * mix(0.6, bar, fine) * smoothstep(0.35, 0.8, night + dusk * 0.5 + rain * 0.6);
                return vec3(0.05);
            }
            float plank = step(0.10, fract(face.y * 4.0));
            return tone * vec3(0.150, 0.108, 0.072) * mix(1.0, 0.72 + 0.28 * plank, fine);
        }
        case 5: case 6: {
            vec3 wall = h.code == 5 ? vec3(0.045, 0.062, 0.080) : vec3(0.060, 0.066, 0.088);
            wall *= 0.8 + 0.35 * step(0.5, fract(floor(p.y / 3.0) * 0.5 + 0.1));
            if (top) return wall * 1.4 * tone;
            float along = h.n.x != 0.0 ? p.z : p.x;
            vec2 id = floor(vec2(along / 1.5, p.y / 3.0));
            float avenue = abs(p.x - 512.0), tower = aurora_hash(floor((h.cell + 0.5 - vec2(512.0, 0.0)) / vec2(17.0, 20.0)) + 5.0);
            // Vertical signs on the avenue: solid bars and blocky lettering.
            float lot = floor(p.z / 20.0), inLot = p.z - lot * 20.0, sign_ = aurora_hash(vec2(lot, step(512.0, p.x)) + 3.0);
            if (h.n.x != 0.0 && avenue < 14.0 && sign_ > 0.22) {
                float from = 4.0 + floor(sign_ * 9.0), wide = 2.0 + floor(aurora_hash(vec2(lot, 8.0)) * 2.0);
                float low = 18.0 + floor(aurora_hash(vec2(lot, 12.0)) * 16.0), high = low + 16.0 + floor(sign_ * 22.0);
                if (inLot > from && inLot < from + wide && p.y > low && p.y < high) {
                    float edge = min(min(inLot - from, from + wide - inLot), min(p.y - low, high - p.y));
                    vec2 g = floor(vec2((inLot - from) / wide * 5.0, p.y * 1.6));
                    float ink = step(0.45, aurora_hash(g + lot * 31.0)) * step(0.5, mod(floor(p.y * 1.6 / 6.0) * 6.0 + g.y, 6.0));
                    vec3 c = neon(aurora_hash(vec2(lot, 30.0) + step(512.0, p.x)));
                    float buzz = 0.93 + 0.07 * sin(time * 9.0 + lot * 5.0) * step(0.8, sign_);
                    glow = c * (edge < 0.22 ? 1.7 : sign_ > 0.62 ? 1.35 * mix(0.35, 1.0, ink) : 0.12 + 1.5 * ink) * buzz;
                    return vec3(0.01);
                }
            }
            float lit = step(mix(0.86, 0.66, tower), aurora_hash(id + tower * 77.0));
            float room = aurora_hash(id * 1.7 + 40.0);
            vec2 w = vec2(fract(along / 1.5), fract(p.y / 3.0));
            float pane = step(0.16, w.x) * step(w.x, 0.84) * step(0.30, w.y) * step(w.y, 0.78);
            pane = mix(0.33, pane, clamp(1.7 - pixel * 1.6, 0.0, 1.0));
            vec3 c = tower > 0.55 ? mix(vec3(0.10, 0.62, 0.78), vec3(0.32, 0.86, 0.95), room) : tower > 0.25 ? mix(vec3(0.12, 0.34, 0.80), vec3(0.45, 0.66, 1.0), room) : vec3(1.0, 0.58, 0.26);
            glow = c * lit * pane * (0.10 + 0.62 * room * room);
            // Thin light lines mark the setbacks.
            glow += neon(tower) * step(deep, 0.35) * 1.3 * step(0.45, tower);
            return wall * tone;
        }
        case 7: {
            gloss = 1.0;
            float mark = step(abs(p.x - 512.0), 0.35) * step(fract(p.z / 8.0), 0.5);
            return vec3(0.012, 0.016, 0.020) * tone + mark * 0.10;
        }
        case 8: return tone * vec3(0.52, 0.50, 0.32) * (top ? 1.0 : 0.72);
        case 10: return tone * vec3(0.20, 0.145, 0.080);
        case 11: {
            if (deep < 1.0) {
                glow = vec3(1.0, 0.58, 0.24) * 3.4;
                return vec3(0.1);
            }
            return vec3(0.055, 0.036, 0.024) * tone;
        }
        case 33: return tone * vec3(0.024, 0.066, 0.034) * (0.75 + 0.4 * aurora_hash(floor(texel / 2.0) + block.y)) * (0.75 + 0.35 * fract((p.y - h.low) / 3.0));
        case 34: {
            // Snow lies on every tier of branches, darker needles show beneath it.
            float tier = fract((p.y - h.low) / 3.0) * 48.0, lip = 34.0 + 9.0 * aurora_hash(vec2(floor(face.x * 8.0), floor((p.y - h.low) / 3.0) + block.x + block.z));
            float white = top ? 1.0 : step(lip, tier) * 0.85;
            return tone * mix(vec3(0.018, 0.058, 0.042) * (0.7 + 0.5 * aurora_hash(floor(texel / 2.0) + block.y)), snow, white);
        }
        case 35: return tone * mix(vec3(0.50, 0.15, 0.025), vec3(0.62, 0.33, 0.040), aurora_hash(floor(h.cell / 7.0)));
        case 36: return tone * vec3(0.66, 0.30, 0.42);
        case 37: {
            glow = vec3(0.05, 0.75, 0.85) * step(abs(p.y - h.low - 2.0), 0.35) * 2.5;
            return vec3(0.02, 0.026, 0.036) * tone;
        }
        case 38: {
            glow = vec3(0.45, 0.16, 0.80) * step(deep, 1.0) * 1.8;
            return tone * vec3(0.105, 0.055, 0.115);
        }
        case 39: return tone * vec3(0.105, 0.072, 0.045);
        case 40: {
            float fall = aurora_noise2(vec2((p.x + p.z) * 6.0, p.y * 0.6 + time * 7.0));
            return mix(vec3(0.20, 0.42, 0.60), vec3(0.85, 0.94, 1.0), smoothstep(0.45, 0.8, fall));
        }
        case 45: {
            glow = deep < 3.0 ? vec3(1.0, 0.42, 0.95) * 4.0 : vec3(0.0);
            return vec3(0.020, 0.014, 0.032) * tone;
        }
        default: return tone * vec3(0.05, 0.13, 0.035);
    }
}

// ---- sky --------------------------------------------------------------------------------------------------------

float curtains(vec2 p, float a) {
    float sum = 0.0;
    for (int k = 0; k < 4; k++) {
        float fk = float(k), angle = -0.12 + fk * 0.19;
        vec2 q = mat2(cos(angle), -sin(angle), sin(angle), cos(angle)) * p;
        float course = 1.1 + fk * 1.55 + (aurora_noise1(q.x * 0.36 + fk * 19.0 + time * 0.010) - 0.5) * 2.7 + 0.16 * sin(q.x * 2.3 + time * 0.13 + fk * 2.0);
        float d = q.y - course;
        if (abs(d) > 1.1) continue;
        float sheet = exp(-d * d * 150.0) + 0.17 * exp(-abs(d) * 4.6);
        float comb = aurora_noise1(q.x * 7.5 + time * 0.12 + fk * 31.0) * (0.5 + 0.5 * aurora_noise1(q.x * 27.0 - time * 0.36));
        float reach = mix(1.0, smoothstep(0.02, 0.75, comb * 1.35 - a * 0.40), smoothstep(0.0, 0.16, a));
        float extent = smoothstep(0.26, 0.66, aurora_noise1(q.x * 0.30 - time * 0.011 + fk * 57.0));
        sum += sheet * reach * (0.35 + comb) * extent;
    }
    return sum;
}

vec3 aurora(vec3 d, float jitter, int samples) {
    float strength = ModelOffset.z * night * (1.0 - rain);
    if (strength <= 0.01 || d.y < 0.02) return vec3(0.0);
    vec2 ground = d.xz / (d.y + 0.13) * 1.25;
    vec2 bend = (vec2(aurora_noise2(ground * 0.45 + vec2(time * 0.014, 3.0)), aurora_noise2(ground * 0.45 + vec2(8.0, -time * 0.012))) - 0.5) * 1.5;
    vec3 low = mix(vec3(0.06, 0.95, 0.52), pow(TextureMat[2].rgb, vec3(2.0)), 0.45);
    vec3 mid = mix(vec3(0.05, 0.52, 0.95), pow(TextureMat[0].rgb, vec3(2.0)), 0.40);
    vec3 high = mix(vec3(0.42, 0.13, 0.95), pow(TextureMat[1].rgb, vec3(2.0)), 0.35);
    if (scene == 6) {
        low = vec3(0.50, 0.20, 0.95);
        mid = vec3(0.16, 0.22, 0.90);
        high = vec3(0.70, 0.20, 0.62);
    }
    vec3 sum = vec3(0.0);
    float norm = 0.0;
    for (int i = 0; i < samples; i++) {
        float a = (float(i) + jitter) / float(samples);
        float body = smoothstep(0.0, 0.04, a) * exp(-a * 2.4);
        vec3 c = a < 0.32 ? mix(low, mid, a / 0.32) : mix(mid, high, (a - 0.32) / 0.68);
        sum += c * curtains((ground + bend) * (1.0 + a * 0.80), a) * body;
        norm += body;
    }
    return sum / max(norm, 0.001) * (scene == 6 ? 1.5 : scene == 2 ? 0.55 : 2.7) * strength * smoothstep(0.02, 0.24, d.y);
}

vec3 sky(vec3 d, float jitter, int samples, bool detail) {
    float up = max(d.y, 0.0);
    vec3 c = mix(horizon, zenith, 1.0 - exp(-up * 4.4));
    float toKey = max(dot(d, key), 0.0);
    if (scene != 2 && scene != 6) {
        c += keyLight * (pow(toKey, 6.0) * 0.045 + pow(toKey, 42.0) * 0.10) * (1.0 - rain * 0.8);
        c += vec3(0.95, 0.28, 0.12) * dusk * exp(-up * 7.0) * 0.5 * pow(toKey, 2.0) * (1.0 - rain);
        c += vec3(0.40, 0.10, 0.34) * dusk * exp(-abs(up - 0.25) * 6.0) * 0.22 * (1.0 - rain);
    }
    if (scene == 6) {
        vec2 q = d.xz / (0.35 + abs(d.y));
        float n = aurora_fbm2(q * 1.7 + time * 0.004);
        c += vec3(0.075, 0.026, 0.150) * smoothstep(0.42, 0.85, n) + vec3(0.02, 0.10, 0.18) * smoothstep(0.5, 0.9, aurora_fbm2(q * 2.3 + 40.0));
    }
    if (detail && night > 0.05 && rain < 0.5) {
        vec2 q = vec2(atan(d.x, d.z), asin(clamp(d.y, -1.0, 1.0))) * 130.0;
        vec2 id = floor(q);
        float r = aurora_hash(id);
        if (r > 0.972) {
            float big = pow(fract(r * 517.3), 6.0), size = 0.055 + 0.13 * big;
            vec2 at = abs(fract(q) - 0.25 - 0.5 * vec2(fract(r * 91.7), fract(r * 37.1)));
            float shine = (0.16 + 1.5 * big) * (0.75 + 0.25 * sin(time * (0.5 + r * 2.0) + r * 900.0));
            c += mix(vec3(0.70, 0.84, 1.0), vec3(1.0, 0.86, 0.70), fract(r * 733.0)) * step(max(at.x, at.y), size) * shine * night * smoothstep(0.02, 0.35, d.y) * (scene == 2 ? 0.25 : 1.0);
        }
        // Now and then a meteor.
        float slot = floor(time / 17.0), run = fract(time / 17.0) * 17.0;
        if (run < 1.1 && scene != 2) {
            vec2 from = vec2(mix(-0.9, 0.7, aurora_hash(vec2(slot, 1.0))), mix(0.42, 0.72, aurora_hash(vec2(slot, 2.0))));
            vec2 way = normalize(vec2(aurora_hash(vec2(slot, 3.0)) - 0.4, -0.35)), w = vec2(atan(d.x, d.z), d.y) - from - way * run * 0.55;
            float along = dot(w, -way), off = abs(dot(w, vec2(-way.y, way.x)));
            c += vec3(0.75, 0.90, 1.0) * step(0.0, along) * exp(-along * 13.0) * smoothstep(0.0022, 0.0, off) * sin(run / 1.1 * PI) * 2.6;
        }
    }
    // Square sun and moon: this is still Minecraft.
    if (scene != 2 && scene != 6 && rain < 0.5) {
        vec3 r = normalize(cross(vec3(0, 1, 0), key)), u = cross(key, r);
        vec2 m = vec2(dot(d, r), dot(d, u)) / max(dot(d, key), 0.01);
        float s = max(abs(m.x), abs(m.y)), size = night > 0.5 ? 0.036 : 0.044;
        if (dot(d, key) > 0.0) {
            float disc = smoothstep(size + 0.0012, size - 0.0012, s);
            vec2 px = floor((m / size * 0.5 + 0.5) * 8.0);
            float seas = night > 0.5 ? 0.80 + 0.20 * step(0.38, aurora_hash(px + 12.0)) : 1.0;
            vec3 face = night > 0.5 ? vec3(0.86, 0.93, 1.0) * 1.7 * seas : keyLight * 3.0;
            c = mix(c, face, disc);
            c += keyLight * exp(-max(s - size, 0.0) * 19.0) * 0.11 * (1.0 - disc);
        }
    }
    if (samples > 0) c += aurora(d, jitter, samples);
    // Thin blocky clouds high above.
    if (detail && d.y > 0.035 && scene != 2 && scene != 6) {
        vec2 q = floor((d.xz / d.y * 11.0 + vec2(time * 0.10, 40.0)) / 0.7) * 0.7;
        float n = aurora_fbm2(q * 0.085);
        float cover = smoothstep(rain > 0.5 ? 0.30 : 0.585, rain > 0.5 ? 0.55 : 0.66, n) * smoothstep(0.035, 0.17, d.y);
        vec3 lit = ambient * 0.9 + keyLight * (0.10 + 0.20 * pow(toKey, 8.0)) + horizon * 0.35;
        c = mix(c, lit, cover * mix(0.38, 0.92, max(day, rain)));
    }
    return c;
}

// ---- light and air ----------------------------------------------------------------------------------------------

vec3 lamps(vec3 p, vec3 n) {
    vec3 sum = vec3(0.0);
    float on = smoothstep(0.35, 0.8, night + dusk * 0.5 + rain * 0.6);
    if (scene == 0 || scene == 4 || scene == 5) {
        vec3 at[4] = vec3[4](vec3(602.5, 46.0, 372.5), vec3(616.5, 47.0, 396.5), vec3(592.0, 46.0, 420.5), vec3(628.0, 48.0, 353.0));
        for (int i = 0; i < 4; i++) {
            vec3 d = (scene == 5 ? at[i] + vec3(-196.0, 0.0, 20.0) : at[i]) - p;
            float r = dot(d, d);
            sum += (0.35 + 0.65 * max(dot(n, d) / sqrt(r + 0.01), 0.0)) / (1.0 + r * 0.028) * exp(-r * 0.0009);
        }
        return sum * vec3(1.0, 0.46, 0.15) * 1.9 * on;
    }
    if (scene == 1) {
        for (int i = -1; i <= 1; i++) {
            float cell = floor(p.z / 22.0) + float(i), z = cell * 22.0 + 11.5, side = mod(cell, 2.0) * 2.0 - 1.0;
            vec3 d = vec3(512.5 + 14.0 * sin(z * 0.022) + side * 5.0, 46.5, z) - p;
            float r = dot(d, d);
            sum += (0.4 + 0.6 * max(dot(n, d) / sqrt(r + 0.01), 0.0)) / (1.0 + r * 0.05);
        }
        return sum * vec3(1.0, 0.63, 0.36) * 0.95;
    }
    if (scene == 2) {
        // Street glow: what all the signs together throw into the canyon.
        float low = exp(-max(p.y - 8.0, 0.0) * 0.020), lot = floor(p.z / 20.0);
        vec3 c = mix(neon(aurora_hash(vec2(lot, 30.0) + step(512.0, p.x))), vec3(0.03, 0.55, 0.65), 0.6);
        return c * low * exp(-abs(p.x - 512.0) * 0.020) * 0.62;
    }
    return sum;
}

vec3 shade(vec3 p, Hit h, float pixel, bool shadows, out float gloss) {
    vec3 glow;
    vec3 albedo = material(p, h, pixel, glow, gloss);
    float ndl = max(dot(h.n, key), 0.0);
    bool leaf = h.code >= 33 && h.code <= 36;
    if (leaf) ndl = 0.25 + 0.75 * ndl;
    if (ndl > 0.0 && shadows) {
        Hit s;
        if (trace(p + h.n * 0.02, key, 190.0, int(mix(40.0, 90.0, ModelViewMat[0].y)), s)) ndl *= 0.0;
    }
    float ao = occlusion(p, h);
    if (leaf) ao *= 0.45 + 0.55 * clamp((p.y - h.low) / max(h.high - h.low, 1.0) + (h.n.y > 0.5 ? 0.4 : 0.0), 0.0, 1.0);
    vec3 air = ambient * (0.72 + 0.28 * h.n.y + 0.12 * h.n.x);
    // The aurora is a light source too.
    vec3 veil = mix(vec3(0.05, 0.62, 0.42), vec3(0.12, 0.32, 0.80), 0.5 + 0.5 * sin(p.x * 0.012 + time * 0.05));
    if (scene != 2 && scene != 6 && rain < 0.5) air += veil * ModelOffset.z * night * 0.060 * (0.6 + 0.4 * h.n.y);
    return albedo * (keyLight * ndl + air * ao + lamps(p, h.n) * ao) + glow;
}

vec4 air(vec3 ro, vec3 rd, float t) {
    // Exponential height fog plus a drifting layer low over water and streets.
    float base = scene == 2 ? 8.0 : floating() ? 20.0 : WATER;
    float density = scene == 2 ? 0.0052 : scene == 1 ? 0.0062 : scene == 4 ? 0.0056 : floating() ? 0.0042 : mix(0.0017, 0.0015, day);
    float fall = scene == 2 ? 0.014 : floating() ? 0.030 : scene == 4 ? 0.016 : 0.027;
    float h0 = max(ro.y - base, 0.0), k = rd.y * fall;
    float amount = density * exp(-h0 * fall) * (abs(k * t) < 0.001 ? t : (1.0 - exp(-k * t)) / k);
    amount += t * density * 0.10;
    float glow = pow(max(dot(rd, key), 0.0), 8.0);
    vec3 c = mist * (1.0 + 0.4 * dusk) + keyLight * (0.05 * glow + 0.012) * (1.0 - rain);
    return vec4(c, 1.0 - exp(-amount));
}

float drift(vec3 p) {
    return aurora_fbm2(p.xz * 0.018 + vec2(time * 0.018, time * 0.006));
}

vec3 look(vec3 ro, vec3 rd, float pixelAngle, float jitter, out float dist);

vec3 mirror(vec3 p, vec3 rd, vec3 n, float jitter, float far) {
    Hit h;
    vec3 r = reflect(rd, n);
    r.y = abs(r.y) + 0.002;
    r = normalize(r);
    vec3 from = p + vec3(0.0, 0.03, 0.0), c;
    float gloss, t = 900.0;
    if (trace(from, r, 900.0, int(mix(70.0, 170.0, ModelViewMat[0].y)), h)) {
        t = h.t;
        c = shade(from + r * h.t, h, (far + h.t) * 0.0016, false, gloss);
    } else {
        c = sky(r, jitter, max(6, int(ModelViewMat[0].x) / 3), false);
    }
    vec4 a = air(from, r, t);
    return mix(c, a.rgb, a.a);
}

vec3 look(vec3 ro, vec3 rd, float pixelAngle, float jitter, out float dist) {
    Hit h;
    bool found = trace(ro, rd, 1100.0, int(mix(150.0, 340.0, ModelViewMat[0].y)), h);
    float t = found ? h.t : 1100.0;
    vec3 c;
    bool lake = !floating() && scene != 2 && scene != 1 && rd.y < 0.0 && (WATER - 0.12 - ro.y) / rd.y < t;
    if (lake) {
        t = (WATER - 0.12 - ro.y) / rd.y;
        vec3 p = ro + rd * t;
        // Ripples in block-sized facets near the viewer, smoothing out with distance.
        vec2 q = floor(p.xz * 8.0) / 8.0;
        float near = 1.0 / (1.0 + t * 0.020), wind = 1.0 + rain * 1.5;
        float a = aurora_noise2(q * vec2(0.55, 1.1) + vec2(time * 0.35, time * 0.22)) - 0.5, b = aurora_noise2(q * vec2(1.7, 2.6) - vec2(time * 0.5, time * 0.31)) - 0.5;
        vec3 n = normalize(vec3((a * 0.045 + b * 0.040) * near * wind, 1.0, (b * 0.055 - a * 0.050) * wind * mix(near, 1.0, 0.25)));
        if (rain > 0.5 && t < 90.0) {
            vec2 g = floor(p.xz * 1.3), f = fract(p.xz * 1.3) - 0.5;
            float life = fract(time * 1.1 + aurora_hash(g)), ring = abs(length(f) - life * 0.45);
            n.xz += normalize(f + 1e-4) * smoothstep(0.06, 0.0, ring) * (1.0 - life) * 0.16;
            n = normalize(n);
        }
        float fresnel = 0.035 + 0.965 * pow(1.0 - max(dot(-rd, n), 0.0), 5.0);
        vec3 body = (ambient * 0.20 + keyLight * 0.012) * vec3(0.10, 0.42, 0.55);
        vec4 floor_ = texelFetch(Sampler0, ivec2(clamp(p.xz, 0.0, 1023.0)), 0) * 255.0;
        float shallow = smoothstep(4.0, 0.0, WATER - floor_.r);
        body += ambient * vec3(0.16, 0.36, 0.34) * shallow * 0.5;
        c = mix(body, mirror(p, rd, n, jitter, t), clamp(fresnel * 1.35, 0.0, 1.0));
        float foam = step(0.62, aurora_noise2(p.xz * 2.2 + time * 0.25)) * smoothstep(1.4, 0.2, WATER - floor_.r);
        c += (ambient + keyLight * 0.12) * foam * 0.35;
        // Glints under the moon or a low sun.
        float glint = pow(max(dot(reflect(rd, normalize(n + vec3(b, 0.0, a) * 0.10)), key), 0.0), 260.0);
        c += keyLight * glint * 2.6 * (1.0 - rain);
    } else if (found) {
        vec3 p = ro + rd * t;
        float gloss;
        c = shade(p, h, t * pixelAngle, true, gloss);
        if (gloss > 0.0 && h.n.y > 0.5) {
            float puddle = smoothstep(0.32, 0.62, aurora_fbm2(p.xz * 0.16));
            float blur = mix(0.10, 0.012, puddle);
            vec3 n = normalize(vec3((aurora_hash(floor(p.xz * 16.0)) - 0.5) * blur, 1.0, (aurora_hash(floor(p.xz * 16.0) + 7.0) - 0.5) * blur * 2.5));
            float fresnel = 0.10 + 0.90 * pow(1.0 - max(-rd.y, 0.0), 5.0);
            c += mirror(p, rd, n, jitter, t) * fresnel * mix(0.42, 1.0, puddle);
        }
    } else {
        c = sky(rd, jitter, int(ModelViewMat[0].x), true);
    }
    if (floating() && rd.y < 0.0) {
        // A sea of cloud beneath the islands.
        float level = (30.0 - ro.y) / rd.y;
        if (level < t) {
            vec3 p = ro + rd * level;
            float n = drift(p * 1.2);
            vec3 cloud = mist * (0.7 + 0.9 * n) + (ambient + keyLight * 0.22) * smoothstep(0.35, 0.75, n) * (scene == 6 ? 0.35 : 0.85);
            c = mix(c, cloud, scene == 6 ? 0.75 : 0.96);
            t = level;
        }
    }
    vec4 a = air(ro, rd, t);
    if (scene != 6) {
        float low = clamp(1.0 - (min(ro.y, ro.y + rd.y * t) - (scene == 2 ? 8.0 : WATER)) / 26.0, 0.0, 1.0);
        a.a = clamp(a.a * (0.72 + 0.62 * drift(ro + rd * min(t, 260.0)) * low + 0.10), 0.0, 1.0);
    }
    if (!found && !lake) a.a *= exp(-max(rd.y, 0.0) * 9.0);
    c = mix(c, a.rgb, a.a);
    if (scene == 2) {
        // Traffic in the air above the avenue.
        for (int i = 0; i < 9; i++) {
            float fi = float(i), lane = mod(fi, 2.0) * 2.0 - 1.0, speed = 26.0 + 9.0 * aurora_hash(vec2(fi, 2.0));
            vec3 at = vec3(512.0 + lane * (3.5 + 3.0 * aurora_hash(vec2(fi, 5.0))), 22.0 + fi * 4.6, 0.0);
            float z = mod(aurora_hash(vec2(fi, 9.0)) * 700.0 + time * speed * -lane, 700.0) + 60.0;
            at.z = z;
            float along = dot(at - ro, rd);
            if (along > 0.0 && along < t) {
                float off = length(ro + rd * along - at), size = 0.28 + along * 0.0011;
                c += (lane > 0.0 ? vec3(1.0, 0.92, 0.80) : vec3(1.0, 0.07, 0.10)) * (exp(-off * off / (size * size)) * 5.0 + exp(-off * 1.1) * 0.10) * exp(-along * 0.004);
            }
        }
    }
    dist = t;
    return c;
}

void main() {
    setup();
    vec2 s = (texCoord * 2.0 - 1.0) * vec2(ModelViewMat[0].z, 1.0);
    // Ultrawide windows see more to the sides, not a cropped middle.
    vec3 ro, at;
    float lens = 0.50, sway = time * 0.045;
    if (scene == 1) {
        ro = vec3(499.4, 46.6, 196.0);
        at = vec3(503.0, 50.5, 246.0);
    } else if (scene == 2) {
        ro = vec3(511.0, 44.0, 141.0);
        at = vec3(512.5, 47.0, 250.0);
        lens = 0.62;
    } else if (floating()) {
        ro = vec3(512.0, 118.0, 262.0);
        at = vec3(538.0, 116.0, 420.0);
        lens = 0.56;
    } else {
        ro = vec3(536.0, 50.5, 236.0);
        at = vec3(546.0, 64.0, 372.0);
    }
    ro.y = max(ro.y, scene == 1 ? columnTop(floor(ro.xz)) + 2.6 : 0.0);
    ro += vec3(sin(sway) * 3.2 + ModelOffset.x * 1.5, sin(sway * 0.73 + 1.0) * 0.9 + ModelOffset.y * 0.9, sin(sway * 0.41) * 3.0) * (scene == 1 ? 0.45 : 1.0);
    at += vec3(ModelOffset.x * 3.0, ModelOffset.y * 1.6, 0.0);
    vec3 f = normalize(at - ro), r = normalize(cross(vec3(0, 1, 0), f)), u = cross(f, r);
    vec3 rd = normalize(f + (r * s.x + u * s.y) * lens);
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float dist;
    vec3 c = look(ro, rd, lens * 2.0 / ModelViewMat[0].w, jitter, dist);
    c *= scene == 2 ? 1.45 : scene == 6 ? 1.5 : mix(mix(1.75, 1.05, dusk), 0.82, day);
    // Filmic shoulder with a soft toe.
    c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
    c = pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2));
    fragColor = vec4(c, 1.0 - exp(-dist * 0.0045));
}
