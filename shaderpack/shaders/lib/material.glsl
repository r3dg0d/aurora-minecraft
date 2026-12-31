struct Material { float smoothness, f0, sss, emission; };

// Sensible surfaces for the game's own blocks. f0 above 229/255 means metal, as in the labPBR convention.
Material blockMaterial(int id, vec3 albedo) {
    Material m = Material(0.10, 0.04, 0.0, 0.0);
    float l = luma(albedo);
    if (id == 10018) m = Material(0.32, 0.04, 0.65, 0.0);
    else if (id == 10031 || id == 10032 || id == 10033) m = Material(0.12, 0.03, 1.0, 0.0);
    else if (id >= 10050 && id < 10110) {
        m.emission = id == 10060 || id == 10061 || id == 10064 || id >= 10076 && id <= 10078 || id >= 10082 ? 0.35 : 0.80;
        if (id == 10050 || id == 10075 || id == 10080) m.emission = 1.0;
    }
#ifdef SURFACE_SHINE
    else if (id == 10009) m = Material(0.90, 0.045, 0.3, 0.0);                                   // ice
    else if (id == 10120) m = Material(0.62 + 0.22 * l, 0.94, 0.0, 0.0);                         // iron and other pale metal
    else if (id == 10121) m = Material(0.70 + 0.16 * l, 0.94, 0.0, 0.0);                         // gold
    else if (id == 10122) m = Material(0.52 + 0.20 * l, 0.94, 0.0, 0.0);                         // copper
    else if (id == 10123) m = Material(0.80, 0.11, 0.1, 0.0);                                    // gem blocks
    else if (id == 10124) m = Material(0.55 + 0.25 * smoothstep(0.02, 0.4, l), 0.05, 0.0, 0.0);  // polished stone, quartz, glazed
    else if (id == 10125) m = Material(0.30 + 0.12 * l, 0.04, 0.0, 0.0);                         // planks, bricks, smooth stone
    else if (id == 10126) m = Material(0.38, 0.03, 0.45, 0.0);                                   // snow
    else if (id == 10127) m = Material(0.88, 0.06, 0.0, 0.0);                                    // obsidian
#endif
    return m;
}
