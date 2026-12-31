#include "/lib/common.glsl"
// Opaque things: records what the surface is. Lighting happens later. Flags: TERRAIN, ENTITY, HAND, PARTICLE
#if defined TERRAIN && (defined SURFACE_DETAIL || defined MATERIAL_MAPS)
#define TANGENTS
#endif
#ifdef VSH
out vec2 uv, lm;
out vec4 tint;
out vec3 normal, player;
flat out int block;
#ifdef TERRAIN
in vec2 mc_Entity;
in vec2 mc_midTexCoord;
#endif
#ifdef TANGENTS
in vec4 at_tangent;
out vec4 tangent;
flat out vec4 sprite;
#endif

void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lm = clamp(((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy - 1.0 / 32.0) * 32.0 / 30.0, 0.0, 1.0);
    tint = gl_Color;
    normal = normalize(mat3(gbufferModelViewInverse) * (gl_NormalMatrix * gl_Normal));
    vec4 view = gl_ModelViewMatrix * gl_Vertex;
    player = playerFromView(view.xyz);
    block = 0;
#ifdef TERRAIN
    int id = int(mc_Entity.x + 0.5);
    block = id;
#ifdef TANGENTS
    tangent = vec4(normalize(mat3(gbufferModelViewInverse) * (gl_NormalMatrix * at_tangent.xyz)), at_tangent.w);
    vec2 size = abs(uv - mc_midTexCoord);
    sprite = vec4(mc_midTexCoord - size, mc_midTexCoord + size);
#endif
#ifdef WAVING
    #include "/lib/wave.glsl"
    view = gbufferModelView * vec4(player, 1.0);
#endif
    if (id == 10031 || id == 10032 || id == 10033) normal = vec3(0.0, 1.0, 0.0);
#endif
    gl_Position = gl_ProjectionMatrix * view;
    gl_Position.xy += taaOffset() * gl_Position.w;
}
#else
#include "/lib/material.glsl"
uniform sampler2D gtexture;
#ifdef ENTITY
uniform vec4 entityColor;
#endif
#if defined TERRAIN && defined MATERIAL_MAPS
uniform sampler2D normals, specular;
#endif
in vec2 uv, lm;
in vec4 tint;
in vec3 normal, player;
flat in int block;
#ifdef TANGENTS
in vec4 tangent;
flat in vec4 sprite;
#endif
/* RENDERTARGETS: 0,1,2,3 */
layout(location = 0) out vec4 over;    // blended things drawn on top add themselves here
layout(location = 1) out vec4 surface; // normal, light levels, smoothness and emission
layout(location = 2) out vec4 base;    // colour, reflectance
layout(location = 3) out vec4 extra;   // translucency, baked occlusion, face normal

void main() {
    vec2 at = uv;
    vec2 dx = dFdx(uv), dy = dFdy(uv);
    vec3 n = normalize(gl_FrontFacing ? normal : -normal), face = n;
    bool plant = block == 10031 || block == 10032 || block == 10033;
    if (plant) n = face = vec3(0.0, 1.0, 0.0);
    float occlusion = 1.0, dist = length(player);
#ifdef TANGENTS
    vec3 t = normalize(tangent.xyz - n * dot(n, tangent.xyz));
    mat3 tbn = mat3(t, cross(t, n) * sign(tangent.w), n);
#if defined MATERIAL_MAPS && defined PARALLAX
    if (!plant && dist < 24.0) {
        // Follows the view ray into the height map (alpha of the normal map).
        vec3 e = normalize(-player) * tbn;
        vec2 span = sprite.zw - sprite.xy, rel = (uv - sprite.xy) / span;
        float amount = PARALLAX_DEPTH * smoothstep(24.0, 12.0, dist);
        if (textureGrad(normals, uv, dx, dy).a > 0.0) {
            const int N = 40;
            vec2 stride = -e.xy / max(e.z, 0.12) * amount / float(N);
            float h = 1.0;
            vec2 r = rel;
            for (int i = 0; i < N; i++) {
                if (textureGrad(normals, sprite.xy + fract(r) * span, dx, dy).a >= h) break;
                r += stride;
                h -= 1.0 / float(N);
            }
            at = sprite.xy + fract(r) * span;
        }
    }
#endif
#endif
    vec4 c = textureGrad(gtexture, at, dx, dy);
#ifdef TERRAIN
    c.rgb *= tint.rgb;
    occlusion = tint.a;
#else
    c *= tint;
#endif
#ifdef ENTITY
    c.rgb = mix(c.rgb, entityColor.rgb, entityColor.a);
#endif
    if (c.a < 0.1) discard;
    vec3 albedo = toLinear(c.rgb);
    Material m = blockMaterial(block, albedo);
    // Bright texels of a lamp glow; its frame does not.
    float peak = max(c.r, max(c.g, c.b)), low = min(c.r, min(c.g, c.b));
    float glow = m.emission * smoothstep(0.45, 0.95, peak + 0.25 * (peak - low) + (m.emission > 0.9 ? 0.3 : 0.0));
#ifdef ENTITY
    m.smoothness = 0.16;
#endif
#ifdef PARTICLE
    n = face = vec3(0.0, 1.0, 0.0);
    m.sss = 1.0;
#endif
#ifdef TANGENTS
#ifdef SURFACE_DETAIL
    // Relief read from the artwork itself: brighter texels stand slightly higher.
    if (!plant && dist < 40.0 && m.emission < 0.1) {
        vec2 px = 1.0 / vec2(textureSize(gtexture, 0)), lo = sprite.xy + px * 0.5, hi = sprite.zw - px * 0.5;
        vec2 gx = dx * vec2(textureSize(gtexture, 0)), gy = dy * vec2(textureSize(gtexture, 0));
        float lod = 0.5 * log2(max(max(dot(gx, gx), dot(gy, gy)), 1e-6));
        if (lod < 2.0) {
            #define TEXEL(o) luma(textureLod(gtexture, clamp(at + (o) * px, lo, hi), 0.0).rgb)
            vec2 slope = vec2(TEXEL(vec2(-1, 0)) - TEXEL(vec2(1, 0)), TEXEL(vec2(0, -1)) - TEXEL(vec2(0, 1)));
            slope = clamp(slope * (block == 10018 ? 0.5 : 1.1), -0.45, 0.45) * smoothstep(40.0, 16.0, dist) * clamp(2.0 - lod, 0.0, 1.0);
            n = normalize(tbn * vec3(slope, 1.0));
        }
    }
#endif
#ifdef MATERIAL_MAPS
    vec4 nm = textureGrad(normals, at, dx, dy), sm = textureGrad(specular, at, dx, dy);
    if (nm.x + nm.y > 0.01 && !plant) {
        vec2 q = nm.xy * 2.0 - 1.0;
        n = normalize(tbn * vec3(q, sqrt(max(1.0 - dot(q, q), 0.05))));
        occlusion *= nm.z > 0.0 ? nm.z : 1.0;
    }
    if (dot(sm, vec4(1.0)) > 0.02) {
        m.smoothness = sm.r;
        m.f0 = max(sm.g, 0.02);
        if (sm.b > 0.255) m.sss = max(m.sss, (sm.b - 0.255) / 0.745);
        if (sm.a > 0.0 && sm.a < 0.999) glow = max(glow, sm.a);
    }
#endif
#endif
    // A normal bent past the silhouette would light up black.
    vec3 eye = normalize(-player);
    n = normalize(n + eye * max(0.02 - dot(n, eye), 0.0) * (plant ? 0.0 : 1.0));
    over = vec4(0.0);
    surface = vec4(packNormal(n), pack2(lm), pack2(vec2(m.smoothness, glow)));
    base = vec4(c.rgb, m.f0);
    extra = vec4(m.sss, occlusion, packNormal(face));
}
#endif
