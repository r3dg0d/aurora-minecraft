{
    float free = id == 10018 ? 0.35 : id == 10031 || id == 10032 ? step(uv.y, mc_midTexCoord.y) : id == 10033 ? 1.0 : 0.0;
    if (free > 0.0) {
        vec3 w = player + cameraPosition;
        float t = frameTimeCounter * WAVE_SPEED;
        // Gusts cross the land as fronts, so whole meadows bow together.
        vec2 wind = normalize(vec2(1.0, 0.35));
        float front = textureLod(noisetex, (w.xz * 0.035 - wind * t * 0.9 + 0.5) / 256.0, 0.0).r * 0.6 + textureLod(noisetex, (w.xz * 0.12 - wind * t * 1.7 + 0.5) / 256.0, 0.0).r * 0.4;
        float gust = 0.30 + 1.25 * front * front + rainStrength * 0.8;
        float reach = id == 10033 ? step(uv.y, mc_midTexCoord.y) * 0.7 + 1.0 : 1.0;
        vec2 sway = vec2(sin(t * 1.9 + w.x * 0.9 + w.z * 0.5), cos(t * 1.6 + w.z * 0.8 - w.x * 0.3)) * 0.050;
        player.xz += (sway + wind * 0.10 * front * (id == 10018 ? 0.3 : 1.0)) * free * gust * reach * smoothstep(0.15, 0.6, lm.y);
    }
}
