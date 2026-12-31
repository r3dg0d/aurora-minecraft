#include "/lib/settings.glsl"
#ifdef VOXELS
// Spreads lamp colours through open cells, one step per frame, following the camera.
layout(local_size_x = 8, local_size_y = 8, local_size_z = 8) in;
const ivec3 workGroups = ivec3(24, 12, 24);
layout(rgba16f) uniform image3D lightA, lightB;
uniform sampler3D voxelTex;
uniform int frameCounter;
uniform vec3 cameraPosition, previousCameraPosition;
#include "/lib/voxel_core.glsl"

vec3 before(ivec3 c) {
    if (any(lessThan(c, ivec3(0))) || any(greaterThanEqual(c, VOXELS_SIZE))) return vec3(0.0);
    return frameCounter % 2 == 0 ? imageLoad(lightB, c).rgb : imageLoad(lightA, c).rgb;
}

void main() {
    ivec3 c = ivec3(gl_GlobalInvocationID);
    vec4 cell = texelFetch(voxelTex, c, 0);
    int lamp = lampOf(cell.a);
    vec3 light = vec3(0.0);
    if (lamp >= 0) {
        light = lampColor(lamp) * 4.0;
    } else if (cell.a < 0.93 || cell.a > 0.93 && cell.a < 0.98) {
        ivec3 from = c + ivec3(floor(cameraPosition)) - ivec3(floor(previousCameraPosition));
        light = before(from + ivec3(1, 0, 0)) + before(from - ivec3(1, 0, 0)) + before(from + ivec3(0, 1, 0)) + before(from - ivec3(0, 1, 0))
            + before(from + ivec3(0, 0, 1)) + before(from - ivec3(0, 0, 1));
        light *= 0.985 / 6.0;
        if (cell.a > 0.93) light *= 0.55;                              // leaves
        else if (cell.a > 0.5) light *= pow(cell.rgb, vec3(1.4)) * 1.1; // stained glass
    }
    if (frameCounter % 2 == 0) imageStore(lightA, c, vec4(light, 1.0)); else imageStore(lightB, c, vec4(light, 1.0));
}
#else
layout(local_size_x = 1) in;
const ivec3 workGroups = ivec3(1, 1, 1);
void main() {}
#endif
