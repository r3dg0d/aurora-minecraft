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
#include "/lib/surface.glsl"
uniform sampler2D colortex0, colortex1, colortex2, colortex3, colortex8, colortex11, depthtex0;
in vec2 uv;
/* RENDERTARGETS: 0,4,1 */
layout(location = 0) out vec4 color;
layout(location = 1) out vec4 copy;
layout(location = 2) out vec4 surface;

// Short march towards the light for detail the shadow map is too coarse for.
float contact(vec3 view, vec3 l, float jitter) {
#ifdef CONTACT_SHADOWS
    float len = 0.045 * -view.z + 0.10;
    if (-view.z > 40.0) return 1.0;
    vec3 go = l * len / 10.0;
    for (int i = 1; i <= 10; i++) {
        vec3 p = view + go * (float(i) - jitter);
        vec3 s = screenFromView(p);
        if (any(lessThan(s.xy, vec2(0.0))) || any(greaterThan(s.xy, vec2(1.0)))) break;
        float d = texture(depthtex0, s.xy).r;
        if (d < 0.56) continue;
        float behind = viewFromDepth(s.xy, d).z - p.z;
        if (behind > 0.012 - view.z * 0.0015 && behind < len * 0.6) return 0.0;
    }
#endif
    return 1.0;
}

void main() {
    vec4 over = texture(colortex0, uv);
    float depth = texture(depthtex0, uv).r, jitter = dither(gl_FragCoord.xy);
    vec3 view = viewFromDepth(uv, depth), player = playerFromView(view), sun = sunDir(), c;
    surface = texture(colortex1, uv);
    if (depth >= 1.0) {
        c = fullSky(normalize(player - gbufferModelViewInverse[3].xyz), sun, AURORA_SAMPLES, jitter);
    } else {
        vec4 base = texture(colortex2, uv), extra = texture(colortex3, uv);
        vec2 lm = unpack2(surface.z), se = unpack2(surface.w);
        vec3 albedo = toLinear(base.rgb), n = unpackNormal(surface.xy), face = unpackNormal(extra.ba);
        bool hand = depth < 0.56;
        soak(albedo, n, se.x, face, player, lm.y, extra.r);
        float metal = step(0.90, base.a);
        #ifdef OCCLUSION
        vec4 around = hand ? vec4(0.0, 0.0, 0.0, 1.0) : texture(colortex8, uv);
#else
        vec4 around = vec4(0.0, 0.0, 0.0, 1.0);
#endif
        float open = pow(around.a, AO_STRENGTH * 1.15) * mix(1.0, extra.g, 0.55);
        vec3 bright = vec3(open);
        // Bright surfaces pass light on inside their own corners, so they darken less and keep their colour.
        vec3 softened = mix(bright, bright / (1.0 - albedo * (1.0 - bright)), 0.7);

        vec3 ambient = ambientLight(n, lm);
#ifdef TRACED_GI
        float traced = hand ? 0.0 : volumeFade(player);
        ambient = mix(ambient * softened, around.rgb * GI_STRENGTH * mix(vec3(1.0), softened, 0.35) + vec3(0.0035, 0.0040, 0.0052), traced);
        vec3 lamps = lampLight(player, face, lm.x) * mix(softened, vec3(0.62) * softened, traced);
#else
        ambient *= softened;
        vec3 lamps = lampLight(player, face, lm.x) * softened;
#endif
        vec3 l = lightDir(), light = ambient + lamps;
        vec3 direct = sunlight(player, face, lm.y, extra.r, jitter);
#ifdef OVERWORLD
        if (extra.r < 0.5) { // shadows from the face, shading from the detailed normal
            float flat_ = max(dot(face, l), 0.05);
            direct *= mix(1.0, clamp(max(dot(n, l), 0.0) / flat_, 0.0, 1.8), 0.85);
        }
        if (luma(direct) > 0.001 && !hand) direct *= mix(contact(view, normalize(mat3(gbufferModelView) * l), jitter), 1.0, extra.r * 0.6);
#endif
        light += direct;
#ifdef END
        light += directLightEnd(n) * softened;
#endif
        light += vec3(0.6, 0.75, 1.0) * flash(player) * lm.y * lm.y * open;
        c = albedo * light * (1.0 - metal * 0.75);
        // Lamps: emission keeps the artwork's own colours but lets them run bright.
        c += albedo * se.y * 5.5 * (0.45 + 0.55 * luma(albedo));
#if defined OVERWORLD
        float rough = sq(1.0 - se.x);
        if (se.x > 0.14 && luma(direct) > 0.0) {
            vec3 f0 = metal > 0.5 ? albedo : vec3(base.a);
            vec3 seen = direct / max(max(dot(n, l), 0.0), 0.08);
            c += min(seen, directLight() * 1.2) * highlight(n, -normalize(player), l, sqrt(rough)) * mix(f0, vec3(1.0), 0.04);
        }
#endif
        surface = vec4(packNormal(n), surface.z, pack2(vec2(se.x, se.y)));
    }
#if defined OVERWORLD && CLOUD_STEPS > 0
    vec4 cloud = texture(colortex11, uv);
    c = c * cloud.a + cloud.rgb;
#endif
    c = c * (1.0 - clamp(over.a, 0.0, 1.0)) + over.rgb;
    color = vec4(max(c, 0.0), 1.0);
    copy = color;
}
#endif
