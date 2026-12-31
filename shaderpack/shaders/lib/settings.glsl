#ifndef AURORA_SETTINGS
#define AURORA_SETTINGS
#define SHADOWS
#define SHADOW_SAMPLES 12 // [4 8 12 20 32]
#define SHADOW_SOFTNESS 1.0 // [0.5 0.75 1.0 1.5 2.0 3.0]
#define CONTACT_SHADOWS
#define AO_SAMPLES 4 // [0 2 4 6 8]
#define AO_STRENGTH 1.0 // [0.5 0.75 1.0 1.25 1.5]
#define COLORED_LIGHT
//#define VOXEL_GI
#define GI_RAYS 1 // [1 2 3 4]
#define GI_STRENGTH 1.0 // [0.5 0.75 1.0 1.25 1.5]
#define SHAFT_STEPS 10 // [0 6 10 16 24]
#define SHAFT_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0]
#define FOG_DENSITY 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0]

#define SURFACE_DETAIL
#define SURFACE_SHINE
//#define MATERIAL_MAPS
//#define PARALLAX
#define PARALLAX_DEPTH 0.20 // [0.10 0.15 0.20 0.25 0.35]
#define PUDDLES

#define WAVING
#define WAVE_SPEED 1.0 // [0.5 0.75 1.0 1.25 1.5]
#define REFLECTION_STEPS 24 // [0 12 24 40]
#define CAUSTICS
#define FOAM

#define CLOUD_STEPS 16 // [0 10 16 24 40]
#define CLOUD_COVER 1.0 // [0.6 0.8 1.0 1.2 1.4]
#define AURORA_NIGHTS 2 // [0 1 2 3]
#define AURORA_SAMPLES 24 // [12 24 36 48]

#define TAA
#define SHARPEN 0.35 // [0.0 0.2 0.35 0.5 0.7]
#define AUTO_EXPOSURE
#define BLOOM 0.35 // [0.0 0.15 0.25 0.35 0.5 0.75]
#define EXPOSURE 1.0 // [0.7 0.85 1.0 1.15 1.3 1.5]
#define SATURATION 1.0 // [0.8 0.9 1.0 1.1 1.2]
//#define DEPTH_OF_FIELD
#define APERTURE 1.0 // [0.5 1.0 1.5 2.0 3.0]
//#define MOTION_BLUR
#define VIGNETTE 0.0 // [0.0 0.15 0.3 0.5]

const int shadowMapResolution = 2048; // [1024 1536 2048 3072 4096]
const float shadowDistance = 128.0; // [64.0 96.0 128.0 192.0 256.0]
const float sunPathRotation = -28.0; // [-40.0 -28.0 -15.0 0.0 15.0 28.0 40.0]

// Iris offers a switch only where a plain #ifdef mentions it.
#ifdef SHADOWS
#endif
#ifdef COLORED_LIGHT
#endif
#ifdef VOXEL_GI
#endif
#ifdef PUDDLES
#endif
#ifdef PARALLAX
#endif

// Voxel light needs the shadow pass, which is where the world is written into the volume.
#if defined COLORED_LIGHT && defined SHADOWS && defined IRIS_FEATURE_CUSTOM_IMAGES
#define VOXELS
#endif
#if defined VOXEL_GI && defined VOXELS
#define TRACED_GI
#endif
#if !defined NETHER && !defined END
#define OVERWORLD
#endif
#if AO_SAMPLES > 0 || defined TRACED_GI
#define OCCLUSION
#endif
#endif
