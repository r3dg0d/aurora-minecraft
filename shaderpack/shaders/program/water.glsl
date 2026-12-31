#include "/lib/common.glsl"
#ifdef VSH
in vec2 mc_Entity;
out vec2 uv, lm;
out vec4 tint;
out vec3 normal, player;
flat out int block;

void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lm = clamp(((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy - 1.0 / 32.0) * 32.0 / 30.0, 0.0, 1.0);
    tint = gl_Color;
    block = int(mc_Entity.x + 0.5);
    normal = normalize(mat3(gbufferModelViewInverse) * (gl_NormalMatrix * gl_Normal));
    player = playerFromView((gl_ModelViewMatrix * gl_Vertex).xyz);
    gl_Position = ftransform();
    gl_Position.xy += taaOffset() * gl_Position.w;
}
#else
#define READ_SHADOW
#define READ_VOXELS
#include "/lib/sky.glsl"
#include "/lib/clouds.glsl"
#include "/lib/shadow.glsl"
#include "/lib/voxel.glsl"
#include "/lib/light.glsl"
#include "/lib/water.glsl"
#include "/lib/reflect.glsl"
uniform sampler2D gtexture, colortex4, depthtex1;
in vec2 uv, lm;
in vec4 tint;
in vec3 normal, player;
flat in int block;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

vec3 skyBehind(vec3 r, vec3 sun, float jitter, float sky) {
#ifdef OVERWORLD
    vec3 far = fullSky(r, sun, 12, jitter);
#if CLOUD_STEPS > 0
    vec4 cl = marchClouds(r, sun, 1e9, 8, jitter);
    far = far * cl.a + cl.rgb;
#endif
    return min(far, vec3(9.0)) * smoothstep(0.1, 0.8, sky);
#else
    return fullSky(r, sun, 0, jitter);
#endif
}

void main() {
    float jitter = dither(gl_FragCoord.xy), dist = length(player);
    vec3 n = normalize(gl_FrontFacing ? normal : -normal), toEye = -normalize(player), sun = sunDir(), l = lightDir();
    vec3 view = (gbufferModelView * vec4(player, 1.0)).xyz;
    vec2 screen = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
    if (block != 10008) {
        vec4 c = texture(gtexture, uv) * tint;
        if (c.a < 0.01) discard;
        vec3 albedo = toLinear(c.rgb);
        float glow = block == 10080 ? 1.6 : 0.0, cosine = max(dot(n, toEye), 0.0), f = 0.04 + 0.96 * schlick(cosine);
        vec3 lit = shade(albedo, n, lm, player, 0.3, glow, jitter);
        if (block == 10010 || block == 10009) { // glass and ice: tinted view through, clear reflection on top
            vec3 behind = texture(colortex4, screen).rgb;
            float body = block == 10009 ? 0.55 : smoothstep(0.55, 1.0, c.a);
            vec3 through = mix(behind * mix(vec3(1.0), albedo * 1.7 + 0.08, min(c.a * 1.6, 1.0)), lit, body * 0.75);
            vec3 r = reflect(-toEye, n);
            vec4 hit = traceScreen(colortex4, depthtex1, view, mat3(gbufferModelView) * r, jitter, min(REFLECTION_STEPS, 24), 0.0);
            vec3 far = skyBehind(vec3(r.x, abs(r.y), r.z), sun, jitter, lm.y * lm.y);
            vec3 result = mix(through, mix(far, hit.rgb, hit.a), f * 0.9);
#ifdef OVERWORLD
            result += directLight() * highlight(n, toEye, l, 0.12) * 0.04 * shadowOnce(player + n * 0.1) * smoothstep(0.2, 0.8, lm.y);
#endif
            color = vec4(result, 1.0);
            return;
        }
        color = vec4(lit, c.a);
        return;
    }
    vec3 flat_ = n;
    if (abs(n.y) > 0.5) {
        vec2 p = (player + cameraPosition).xz, slope = waveSlope(p, dist);
#ifdef OVERWORLD
        if (rainStrength > 0.01 && dist < 32.0 && lm.y > 0.9) slope += rainSlope(p) * 0.13 * rainStrength;
#endif
        n = normalize(vec3(-slope.x, 1.0, -slope.y)) * sign(n.y);
        // Waves seen edge-on never turn away from the eye.
        n = normalize(n + toEye * max(0.03 - dot(n, toEye), 0.0));
    }
    bool below = isEyeInWater == 1;
    vec2 bend = (mat3(gbufferModelView) * (n - flat_)).xy;
    vec2 bent = screen + bend * 0.16 / (1.0 + dist * 0.10);
    float behind = texture(depthtex1, bent).r;
    if (behind < gl_FragCoord.z || any(lessThan(bent, vec2(0.0))) || any(greaterThan(bent, vec2(1.0)))) { // would show something in front of the surface
        bent = screen;
        behind = texture(depthtex1, screen).r;
    }
    vec3 bed = viewFromDepth(bent, behind);
    float depth = below ? 0.0 : length(bed - view);
    vec3 pigment = toLinear(tint.rgb);
    vec3 absorb = exp(-depth * mix(vec3(0.36, 0.095, 0.060), vec3(0.26) * (1.0 - pigment), 0.30));
    // Light that turned around inside the water.
    vec3 sunIn = vec3(0.0);
#ifdef OVERWORLD
    vec3 lit = shadowOnce(player) * cloudShadow(player + cameraPosition, l);
    sunIn = directLight() * lit * max(l.y, 0.0) * smoothstep(0.2, 0.8, lm.y);
#else
    vec3 lit = vec3(0.0);
#endif
    vec3 body = mix(vec3(0.010, 0.066, 0.078), pigment * vec3(0.30, 0.42, 0.34), 0.45);
    vec3 scatter = body * (sunIn * 0.42 + ambientLight(vec3(0, 1, 0), lm) + lampLight(player, flat_, lm.x));
    vec3 c = texture(colortex4, bent).rgb * absorb + scatter * (1.0 - absorb);
#ifdef OVERWORLD
    // Thin crests let the low sun through.
    c += directLight() * lit * vec3(0.02, 0.10, 0.085) * pow(max(dot(-toEye, l), 0.0), 4.0) * smoothstep(0.02, 0.16, length(n.xz)) * (1.0 - absorb.r) * smoothstep(0.2, 0.8, lm.y);
#endif

#ifdef FOAM
    if (!below && abs(flat_.y) > 0.5) {
        vec3 floor_ = playerFromView(viewFromDepth(screen, texture(depthtex1, screen).r));
        float shallow = max(player.y - floor_.y, 0.0);
        vec2 p = (player + cameraPosition).xz;
        float t = frameTimeCounter * WAVE_SPEED, lace = noise2(p * 2.3 + vec2(t * 0.25, 0.0)) * 0.6 + noise2(p * 5.9 - vec2(0.0, t * 0.35)) * 0.4;
        // Waves run up the shore, leaving lace behind.
        float run = 0.5 + 0.5 * sin(shallow * 5.0 - t * 1.4 + noise2(p * 0.4) * 5.0);
        float foam = smoothstep(0.62, 0.10, shallow) * smoothstep(0.50, 0.74, lace + run * 0.22) * smoothstep(40.0, 18.0, dist);
        c = mix(c, vec3(0.80) * (ambientLight(vec3(0, 1, 0), lm) + lampLight(player, flat_, lm.x) + sunIn * 0.8), foam * 0.62);
    }
#endif

    float cosine = max(dot(n, toEye), 0.0), fresnel = 0.02 + 0.98 * schlick(cosine);
    if (below) fresnel = mix(1.0, fresnel, smoothstep(0.62, 0.72, cosine)); // total internal reflection
    vec3 r = reflect(-toEye, n);
    if (!below) r.y = max(abs(r.y), 0.01);
    vec4 hit = traceScreen(colortex4, depthtex1, view, normalize(mat3(gbufferModelView) * r), jitter, REFLECTION_STEPS, 0.0);
    vec3 far = below ? scatter * 1.5 : hit.a > 0.98 ? vec3(0.0) : skyBehind(r, sun, jitter, lm.y);
    c = mix(c, mix(far, hit.rgb, hit.a), fresnel);
#ifdef OVERWORLD
    if (!below) c += min(directLight() * lit * highlight(n, toEye, l, 0.16 + 0.10 * smoothstep(20.0, 160.0, dist)) * 0.030, vec3(9.0)) * smoothstep(0.2, 0.8, lm.y);
#endif
    color = vec4(max(c, 0.0), 1.0);
}
#endif
