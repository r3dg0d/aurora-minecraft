#include "/lib/common.glsl"
#ifdef VSH
in vec2 mc_Entity;
out vec2 uv, lm;
out vec4 tint;
out vec3 normal, player;
flat out float water;

void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lm = clamp(((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy - 1.0 / 32.0) * 32.0 / 30.0, 0.0, 1.0);
    tint = gl_Color;
    water = abs(mc_Entity.x - 10008.0) < 0.5 ? 1.0 : 0.0;
    normal = normalize(mat3(gbufferModelViewInverse) * (gl_NormalMatrix * gl_Normal));
    player = playerFromView((gl_ModelViewMatrix * gl_Vertex).xyz);
    gl_Position = ftransform();
}
#else
#define READ_SHADOW
#include "/lib/sky.glsl"
#include "/lib/shadow.glsl"
#include "/lib/light.glsl"
uniform sampler2D gtexture, colortex4, depthtex1;
in vec2 uv, lm;
in vec4 tint;
in vec3 normal, player;
flat in float water;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

float waveHeight(vec2 p) {
    float t = frameTimeCounter * WAVE_SPEED;
    return noise2(p * 0.55 + t * vec2(0.42, 0.18)) * 0.55 + noise2(p * 1.35 - t * vec2(0.30, 0.52)) * 0.28 + noise2(p * 3.1 + t * vec2(-0.6, 0.7)) * 0.10;
}

vec3 waveNormal(vec2 p, float distance) {
    const float e = 0.08;
    float h = waveHeight(p), strength = 0.20 / (1.0 + distance * 0.025);
    return normalize(vec3((h - waveHeight(p + vec2(e, 0.0))) / e * strength, 1.0, (h - waveHeight(p + vec2(0.0, e))) / e * strength));
}

vec4 traceScreen(vec3 origin, vec3 dir, float jitter) {
#if REFLECTION_STEPS > 0
    float stride = max(0.35, -origin.z * 0.03);
    vec3 at = origin + dir * stride * (0.4 + jitter);
    for (int i = 0; i < REFLECTION_STEPS; i++) {
        vec4 clip = gbufferProjection * vec4(at, 1.0);
        vec3 s = clip.xyz / clip.w * 0.5 + 0.5;
        if (clip.w <= 0.0 || any(lessThan(s.xy, vec2(0.0))) || any(greaterThan(s.xy, vec2(1.0)))) break;
        float d = texture(depthtex1, s.xy).r;
        if (d < s.z && d < 1.0) {
            float behind = viewFromDepth(s.xy, d).z - at.z;
            if (behind < stride * 2.5 + 0.5) {
                vec2 edge = smoothstep(vec2(0.0), vec2(0.12), s.xy) * smoothstep(vec2(0.0), vec2(0.12), 1.0 - s.xy);
                return vec4(texture(colortex4, s.xy).rgb, edge.x * edge.y);
            }
        }
        stride *= 1.16;
        at += dir * stride;
    }
#endif
    return vec4(0.0);
}

void main() {
    float jitter = dither(gl_FragCoord.xy);
    vec3 n = normalize(gl_FrontFacing ? normal : -normal);
    if (water < 0.5) {
        vec4 c = texture(gtexture, uv) * tint;
        if (c.a < 0.01) discard;
        color = vec4(shade(toLinear(c.rgb), n, lm, player, 0.0, 0.0, jitter), c.a);
        return;
    }
    vec3 toEye = -normalize(player), sun = sunDir(), l = lightDir();
    float dist = length(player);
    if (abs(n.y) > 0.5) n = waveNormal((player + cameraPosition).xz, dist) * sign(n.y);
    vec2 screen = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
    vec3 view = (gbufferModelView * vec4(player, 1.0)).xyz;

    vec2 bent = screen + n.xz * 0.045 / (1.0 + dist * 0.08);
    float behind = texture(depthtex1, bent).r;
    if (behind < gl_FragCoord.z) { // would pick up something in front of the surface
        bent = screen;
        behind = texture(depthtex1, screen).r;
    }
    float depth = isEyeInWater == 1 ? 0.0 : max(0.0, view.z - viewFromDepth(bent, behind).z);
    vec3 pigment = toLinear(tint.rgb);
    vec3 absorb = exp(-depth * mix(vec3(0.42, 0.13, 0.085), vec3(0.30) * (1.0 - pigment), 0.35));
    vec3 scatter = shade(pigment * vec3(0.050, 0.095, 0.095) + vec3(0.002, 0.009, 0.011), vec3(0.0, 1.0, 0.0), lm, player, 0.0, 0.0, jitter);
    vec3 c = texture(colortex4, bent).rgb * absorb + scatter * (1.0 - absorb);

    float cosine = max(dot(n, toEye), 0.0);
    float fresnel = 0.02 + 0.98 * pow(1.0 - cosine, 5.0);
    if (isEyeInWater == 1) fresnel = cosine < 0.66 ? 1.0 : fresnel;
    vec3 r = reflect(-toEye, n);
    r.y = isEyeInWater == 1 ? r.y : abs(r.y);
    vec4 hit = traceScreen(view, normalize(mat3(gbufferModelView) * r), jitter);
    vec3 far = isEyeInWater == 1 ? scatter : fullSky(r, sun, 10, jitter) * smoothstep(0.1, 0.7, lm.y);
    c = mix(c, mix(min(far, vec3(6.0)), hit.rgb, hit.a), fresnel);
#if !defined NETHER && !defined END
    vec3 h = normalize(l + toEye);
    float glint = pow(max(dot(n, h), 0.0), 420.0) * 7.0;
    if (glint > 0.001) c += directLight(sun) * glint * shadowAt(player, vec3(0.0, 1.0, 0.0), 1.0, jitter) * smoothstep(0.2, 0.8, lm.y);
#endif
    color = vec4(c, 1.0);
}
#endif
