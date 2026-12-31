#include "/lib/settings.glsl"
#ifdef VOXELS
#extension GL_ARB_shader_image_load_store : enable
#extension GL_ARB_shading_language_packing : enable
#endif
#include "/lib/common.glsl"
#include "/lib/shadow.glsl"
#ifdef VSH
in vec2 mc_Entity;
in vec2 mc_midTexCoord;
uniform mat4 shadowModelViewInverse;
uniform int renderStage;
#ifdef VOXELS
in vec4 at_midBlock;
uniform sampler2D gtexture;
layout(rgba8) uniform writeonly image3D voxelImg;
#include "/lib/voxel.glsl"
#endif
out vec2 uv;
out vec4 tint;
out vec3 world;
flat out float water;

void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    vec2 lm = clamp((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy, 0.0, 1.0);
    tint = gl_Color;
    int id = int(mc_Entity.x + 0.5);
    vec3 player = (shadowModelViewInverse * (gl_ModelViewMatrix * gl_Vertex)).xyz;
    bool terrain = renderStage == MC_RENDER_STAGE_TERRAIN_SOLID || renderStage == MC_RENDER_STAGE_TERRAIN_CUTOUT || renderStage == MC_RENDER_STAGE_TERRAIN_CUTOUT_MIPPED || renderStage == MC_RENDER_STAGE_TERRAIN_TRANSLUCENT;
#ifdef VOXELS
    // Plants, rails and the like (10031..10049) and water let light through and are left out.
    if (terrain && id != 10008 && !(id >= 10031 && id < 10050)) {
        vec3 v = toVoxel(player + at_midBlock.xyz / 64.0);
        if (inVolume(v)) {
            vec3 c = textureLod(gtexture, mc_midTexCoord, 4.0).rgb * tint.rgb;
            float kind = id >= 10050 && id < 10110 ? float(id - 10050 + 10) / 255.0 : id == 10010 ? 0.9 : id == 10018 ? 0.95 : 1.0;
            imageStore(voxelImg, ivec3(v), vec4(c, kind));
        }
    }
#endif
#ifdef WAVING
    if (terrain)
    #include "/lib/wave.glsl"
#endif
    world = player + cameraPosition;
    water = id == 10008 && terrain ? 1.0 : 0.0;
    gl_Position = gl_ProjectionMatrix * (shadowModelView * vec4(player, 1.0));
    gl_Position.xyz = bendShadow(gl_Position.xyz);
}
#else
#include "/lib/water.glsl"
uniform sampler2D gtexture;
in vec2 uv;
in vec4 tint;
in vec3 world;
flat in float water;
layout(location = 0) out vec4 color;

// The colour buffer holds what passes through, as the square root of transmission / 2.5.
void main() {
    vec4 c = texture(gtexture, uv) * tint;
    if (water > 0.5) {
        vec3 pass = vec3(0.70, 0.90, 0.96);
#ifdef CAUSTICS
        pass *= 0.50 + 2.4 * caustics(world.xz + world.y * 0.4);
#endif
        color = vec4(sqrt(min(pass / 2.5, 1.0)), 1.0);
        return;
    }
    if (c.a < 0.1) discard;
    color = vec4(sqrt(toLinear(c.rgb) * (1.0 - c.a * 0.5) / 2.5), 1.0);
}
#endif
