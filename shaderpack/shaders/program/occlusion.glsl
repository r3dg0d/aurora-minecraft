#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
#define READ_SHADOW
#define READ_VOXELS
#include "/lib/sky.glsl"
#include "/lib/shadow.glsl"
#include "/lib/voxel.glsl"
#include "/lib/light.glsl"
uniform sampler2D colortex1, colortex3, colortex7, colortex6, depthtex0;
in vec2 uv;
/* RENDERTARGETS: 7 */
layout(location = 0) out vec4 result; // rgb: traced light (or its age in r), a: openness

vec2 noisePair(vec2 px, float i) {
    float f = float(frameCounter % 64) + i * 17.0;
    return fract(vec2(fract(52.9829189 * fract(dot(px + f * 5.588238, vec2(0.06711056, 0.00583715)))), hash12(px + f * 1.618)) );
}

// Ground-truth style horizon search: how much of the hemisphere is open, along a few slices of the screen.
float openness(vec3 view, vec3 n, vec2 rnd) {
    vec3 v = normalize(-view);
    float sum = 0.0;
    float reach = 1.6, size = min(reach * gbufferProjection[1][1] * 0.5 / -view.z, 0.25);
    int slices = AO_SAMPLES / 2;
    for (int s = 0; s < slices; s++) {
        float an = (float(s) + rnd.x) * PI / float(slices);
        vec2 w = vec2(cos(an), sin(an));
        vec3 slice = vec3(w, 0.0), axis = normalize(cross(slice, v)), flat_ = slice - v * dot(slice, v);
        vec3 pn = n - axis * dot(n, axis);
        float len = max(length(pn), 1e-4), gamma = sign(dot(flat_, pn)) * acos(clamp(dot(pn, v) / len, -1.0, 1.0));
        vec2 h = vec2(-1.0);
        for (int side = 0; side < 2; side++) {
            vec2 go = w * (side == 0 ? 1.0 : -1.0) * vec2(viewHeight / viewWidth, 1.0) * size;
            for (int i = 0; i < 4; i++) {
                float k = (float(i) + rnd.y + 0.1) / 4.0;
                vec2 at = uv + go * k * k;
                if (any(lessThan(at, vec2(0.0))) || any(greaterThan(at, vec2(1.0)))) break;
                float z = texture(depthtex0, at).r;
                if (z < 0.56) continue;
                vec3 q = viewFromDepth(at, z) - view;
                float r2 = dot(q, q), c = dot(q, v) * inversesqrt(max(r2, 1e-6));
                h[side] = max(h[side], mix(-1.0, c, clamp(1.4 - r2 / (reach * reach) * 1.4, 0.0, 1.0)));
            }
        }
        float h1 = gamma + max(-acos(h.y) - gamma, -PI * 0.5), h2 = gamma + min(acos(h.x) - gamma, PI * 0.5);
        float arc = 0.25 * (-cos(2.0 * h1 - gamma) + cos(gamma) + 2.0 * h1 * sin(gamma) - cos(2.0 * h2 - gamma) + cos(gamma) + 2.0 * h2 * sin(gamma));
        sum += len * arc;
    }
    return clamp(sum / float(slices), 0.0, 1.0);
}

#ifdef TRACED_GI
// One bounce of light: walks a ray through the block grid and shades whatever it meets.
vec3 traceRay(vec3 player, vec3 dir, float sky, vec3 sun) {
    vec3 v = toVoxel(player);
    ivec3 cell = ivec3(floor(v)), go = ivec3(sign(dir));
    vec3 inv = 1.0 / max(abs(dir), vec3(1e-5)), side = (vec3(greaterThan(dir, vec3(0.0))) * 1.0 + (0.0 - fract(v)) * sign(dir)) * inv;
    vec3 tint = vec3(1.0);
    float t = 0.0;
    for (int i = 0; i < 44; i++) {
        bvec3 m = lessThanEqual(side, min(side.yzx, side.zxy));
        vec3 mask = m.x ? vec3(1, 0, 0) : m.y ? vec3(0, 1, 0) : vec3(0, 0, 1);
        t = dot(side, mask);
        side += mask * inv;
        ivec3 open = cell;
        cell += ivec3(mask) * go;
        if (any(lessThan(cell, ivec3(1))) || any(greaterThanEqual(cell, VOXELS_SIZE - 1))) break;
        vec4 c = texelFetch(voxelTex, cell, 0);
        if (c.a <= 0.002) continue;
        int lamp = lampOf(c.a);
        if (lamp >= 0) return tint * lampColor(lamp) * 1.6;
        vec3 albedo = toLinear(c.rgb);
        if (c.a > 0.88 && c.a < 0.92) { tint *= albedo; continue; }
        if (c.a > 0.93 && c.a < 0.97 && hash12(gl_FragCoord.xy + float(i * 7 + frameCounter % 64)) < 0.35) continue; // gaps between leaves
        vec3 n = -mask * vec3(go), hit = player + dir * t + n * 0.02;
        vec3 flood = (frameCounter % 2 == 0 ? texelFetch(lightTexA, open, 0) : texelFetch(lightTexB, open, 0)).rgb;
        vec3 light = flood * 1.4;
#ifdef OVERWORLD
        float ndl = max(dot(n, lightDir()), 0.0);
        if (ndl > 0.0) light += directLight() * ndl * shadowOnce(hit + n * 0.08);
        light += (skyAmbient() + auroraGlow()) * sky * sky * 0.45;
#else
        light += ambientLight(n, vec2(0.0)) * 0.6;
#endif
        return tint * albedo * light;
    }
#ifdef OVERWORLD
    return tint * (atmosphere(dir, sun) * 1.15 + auroraGlow()) * sky * sky;
#else
    return tint * ambientLight(dir, vec2(0.0)) * 1.1;
#endif
}
#endif

void main() {
    float depth = texture(depthtex0, uv).r;
    result = vec4(0.0, 0.0, 0.0, 1.0);
    if (depth >= 1.0 || depth < 0.56) return;
    vec3 view = viewFromDepth(uv, depth), player = playerFromView(view);
    vec4 g = texture(colortex1, uv);
    vec3 face = unpackNormal(texture(colortex3, uv).ba), n = unpackNormal(g.xy);
#if AO_SAMPLES > 0
    result.a = openness(view + mat3(gbufferModelView) * face * 0.02, mat3(gbufferModelView) * face, noisePair(gl_FragCoord.xy, 0.0));
#endif
#ifdef TRACED_GI
    vec3 sun = sunDir();
    float sky = unpack2(g.z).y;
    if (volumeFade(player) > 0.0) {
        mat3 b = basis(n);
        for (int i = 0; i < GI_RAYS; i++) {
            vec2 r = noisePair(gl_FragCoord.xy + 31.0, float(i));
            float an = r.x * 2.0 * PI, s = sqrt(r.y);
            vec3 d = b * vec3(cos(an) * s, sin(an) * s, sqrt(1.0 - r.y));
            if (dot(d, face) < 0.02) d = reflect(d, face);
            result.rgb += min(traceRay(player + face * 0.03, d, sky, sun), vec3(6.0));
        }
        result.rgb /= float(GI_RAYS);
    }
#endif
#ifdef TAA
    vec3 was = previousScreen(player, false);
    if (all(greaterThan(was.xy, vec2(0.0))) && all(lessThan(was.xy, vec2(1.0)))) {
        float seen = texture(colortex6, was.xy).a;
        float slant = max(abs(dot(normalize(player), face)), 0.08);
        if (abs(seen - was.z) < was.z * 0.012 / slant + 0.02) {
#ifdef TRACED_GI
            result = mix(result, texture(colortex7, was.xy), vec4(vec3(0.955), 0.90));
#else
            result = mix(result, texture(colortex7, was.xy), 0.90);
#endif
        }
    }
#endif
}
#endif
