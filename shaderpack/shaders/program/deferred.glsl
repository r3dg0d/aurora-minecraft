#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
void main() { uv = gl_MultiTexCoord0.xy; gl_Position = ftransform(); }
#else
#include "/lib/sky.glsl"
uniform sampler2D colortex0, depthtex0;
in vec2 uv;
/* RENDERTARGETS: 0,4 */
layout(location = 0) out vec4 color;
layout(location = 1) out vec4 copy;

// Fills in the sky, then keeps a copy of the finished opaque scene for water to refract and reflect.
void main() {
    color = texture(colortex0, uv);
    if (texture(depthtex0, uv).r >= 1.0) {
        vec3 dir = normalize(playerFromView(viewFromDepth(uv, 1.0)) - gbufferModelViewInverse[3].xyz);
        color = vec4(fullSky(dir, sunDir(), AURORA_SAMPLES, dither(gl_FragCoord.xy)), 1.0);
    }
    copy = color;
}
#endif
