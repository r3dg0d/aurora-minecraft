#include "/lib/common.glsl"
// Blended things, lit as they are drawn. Flags: NOTEX, ENTITY, WEATHER, UNLIT, PARTICLE
#ifdef VSH
out vec2 uv, lm;
out vec4 tint;
out vec3 normal, player;

void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lm = clamp(((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy - 1.0 / 32.0) * 32.0 / 30.0, 0.0, 1.0);
    tint = gl_Color;
    normal = normalize(mat3(gbufferModelViewInverse) * (gl_NormalMatrix * gl_Normal));
    vec4 view = gl_ModelViewMatrix * gl_Vertex;
    player = playerFromView(view.xyz);
#ifdef WEATHER
    // Rain leans with the wind, harder in a gust.
    float gust = 0.6 + 0.8 * textureLod(noisetex, vec2(frameTimeCounter * 0.004, 0.5), 0.0).r;
    player.xz -= vec2(1.0, 0.35) * (player.y + 4.0) * 0.16 * gust;
    view = gbufferModelView * vec4(player, 1.0);
#endif
    gl_Position = gl_ProjectionMatrix * view;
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
uniform sampler2D gtexture;
#ifdef ENTITY
uniform vec4 entityColor;
#endif
in vec2 uv, lm;
in vec4 tint;
in vec3 normal, player;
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
    if (c.a < 0.02) discard;
    vec3 albedo = toLinear(c.rgb);
#ifdef UNLIT
    color = vec4(albedo * UNLIT, c.a);
#elif defined WEATHER
    // Snowflakes stay flakes; rain becomes thin streaks that pick up the light around them.
    float snow = smoothstep(0.75, 0.95, min(c.r, min(c.g, c.b)));
    vec3 l = ambientLight(vec3(0, 1, 0), vec2(lm.x, max(lm.y, 0.6))) + lampLight(player, vec3(0, 1, 0), lm.x) + vec3(0.6, 0.75, 1.0) * flash(player);
    vec3 toLight = lightDir();
    l += directLight() * 0.4 * pow(max(dot(normalize(player), toLight), 0.0), 8.0);
    color = vec4(mix(vec3(0.75, 0.85, 1.0), vec3(1.0), snow) * l * mix(1.0, 1.25, snow), c.a * mix(0.30, 0.85, snow) * smoothstep(0.8, 3.5, length(player)));
#else
    vec3 n = normalize(gl_FrontFacing ? normal : -normal);
    float sss = 0.0;
#ifdef PARTICLE
    n = vec3(0.0, 1.0, 0.0);
    sss = 1.0;
#endif
    color = vec4(shade(albedo, n, lm, player, sss, 0.0, dither(gl_FragCoord.xy)), c.a);
#endif
}
#endif
