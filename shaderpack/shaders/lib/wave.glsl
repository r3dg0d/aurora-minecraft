{
    float free = id == 10018 ? 0.35 : id == 10031 || id == 10032 ? step(uv.y, mc_midTexCoord.y) : id == 10033 ? 1.0 : 0.0;
    if (free > 0.0) {
        vec3 w = player + cameraPosition;
        float t = frameTimeCounter * WAVE_SPEED;
        float gust = 0.35 + 0.9 * noise2(w.xz * 0.05 - t * vec2(0.55, 0.2)) + rainStrength * 0.8;
        float reach = id == 10033 ? step(uv.y, mc_midTexCoord.y) * 0.7 + 1.0 : 1.0;
        player.xz += vec2(sin(t * 1.9 + w.x * 0.9 + w.z * 0.5), cos(t * 1.6 + w.z * 0.8 - w.x * 0.3)) * 0.055 * free * gust * reach * smoothstep(0.15, 0.6, lm.y);
    }
}
