#define SHADOWS
#define SHADOW_SAMPLES 12 // [4 8 12 20 32]
#define SHADOW_SOFTNESS 1.0 // [0.5 0.75 1.0 1.5 2.0 3.0]
#define WAVING
#define WAVE_SPEED 1.0 // [0.5 0.75 1.0 1.25 1.5]
#define REFLECTION_STEPS 24 // [0 12 24 40]
#define SHAFT_STEPS 10 // [0 6 10 16 24]
#define SHAFT_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0]
#define CLOUDS
#define AURORA_NIGHTS 2 // [0 1 2 3]
#define AURORA_SAMPLES 24 // [12 24 36 48]
#define BLOOM 0.35 // [0.0 0.15 0.25 0.35 0.5 0.75]
#define EXPOSURE 1.0 // [0.7 0.85 1.0 1.15 1.3 1.5]
#define SATURATION 1.0 // [0.8 0.9 1.0 1.1 1.2]

const int shadowMapResolution = 2048; // [1024 1536 2048 3072 4096]
const float shadowDistance = 128.0; // [64.0 96.0 128.0 192.0 256.0]
const float sunPathRotation = -28.0; // [-40.0 -28.0 -15.0 0.0 15.0 28.0 40.0]
