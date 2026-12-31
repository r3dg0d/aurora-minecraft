#include "/lib/common.glsl"
// Flags: TERRAIN, ENTITY, UNLIT, NOTEX
#ifdef VSH
out vec2 uv, lm;
out vec4 tint;
out vec3 normal, player;
flat out float foliage, emission;
#ifdef TERRAIN
in vec2 mc_Entity;
in vec2 mc_midTexCoord;
#endif

void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lm = clamp(((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy - 1.0 / 32.0) * 32.0 / 30.0, 0.0, 1.0);
    tint = gl_Color;
    normal = normalize(mat3(gbufferModelViewInverse) * (gl_NormalMatrix * gl_Normal));
    vec4 view = gl_ModelViewMatrix * gl_Vertex;
    player = playerFromView(view.xyz);
    foliage = 0.0;
    emission = 0.0;
#ifdef TERRAIN
    int id = int(mc_Entity.x + 0.5);
    foliage = id == 10031 || id == 10032 || id == 10033 ? 1.0 : id == 10018 ? 0.65 : 0.0;
    emission = id == 10050 ? 1.6 : id == 10051 ? 0.7 : 0.0;
#ifdef WAVING
    #include "/lib/wave.glsl"
    view = gbufferModelView * vec4(player, 1.0);
#endif
    if (foliage > 0.9) normal = vec3(0.0, 1.0, 0.0);
#endif
    gl_Position = gl_ProjectionMatrix * view;
#ifdef FIXED_POSITION
    gl_Position = ftransform();
#endif
}
#else
#define READ_SHADOW
#include "/lib/sky.glsl"
#include "/lib/shadow.glsl"
#include "/lib/light.glsl"
uniform sampler2D gtexture;
#ifdef ENTITY
uniform vec4 entityColor;
#endif
in vec2 uv, lm;
in vec4 tint;
in vec3 normal, player;
flat in float foliage, emission;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

void main() {
#ifdef NOTEX
    vec4 c = tint;
#else
    vec4 c = texture(gtexture, uv) * tint;
#endif
#ifdef ENTITY
    c.rgb = mix(c.rgb, entityColor.rgb, entityColor.a);
#endif
    if (c.a < 0.1) discard;
#ifdef WEATHER
    c = vec4(mix(vec3(luma(c.rgb)), c.rgb, 0.25) * 1.25, c.a * 0.38);
#endif
    vec3 albedo = toLinear(c.rgb);
#ifdef UNLIT
    color = vec4(albedo * UNLIT, c.a);
#else
    vec3 n = normalize(gl_FrontFacing || foliage > 0.5 ? normal : -normal);
    // Bright texels of a lamp glow; its frame does not.
    float glow = emission * smoothstep(0.10, 0.60, luma(albedo) + 0.2 * step(1.0, emission));
    color = vec4(shade(albedo, n, lm, player, foliage, glow, dither(gl_FragCoord.xy)), c.a);
#endif
}
#endif
