#include "/lib/common.glsl"
#include "/lib/shadow.glsl"
#ifdef VSH
in vec2 mc_Entity;
in vec2 mc_midTexCoord;
uniform mat4 shadowModelViewInverse;
out vec2 uv;
out vec4 tint;

void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    vec2 lm = clamp((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy, 0.0, 1.0);
    tint = gl_Color;
    int id = int(mc_Entity.x + 0.5);
    vec3 player = (shadowModelViewInverse * (gl_ModelViewMatrix * gl_Vertex)).xyz;
#ifdef WAVING
    #include "/lib/wave.glsl"
#endif
    gl_Position = gl_ProjectionMatrix * (shadowModelView * vec4(player, 1.0));
    gl_Position.xyz = bendShadow(gl_Position.xyz);
    if (id == 10008) gl_Position = vec4(-10.0); // water does not darken what lies beneath it
}
#else
uniform sampler2D gtexture;
in vec2 uv;
in vec4 tint;
layout(location = 0) out vec4 color;

void main() {
    color = texture(gtexture, uv) * tint;
    if (color.a < 0.1) discard;
}
#endif
