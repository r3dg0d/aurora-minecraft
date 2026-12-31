"""Assembles the AURORA shader pack: writes the per-dimension entry files and a reproducible zip. Usage: build_shaderpack.py VERSION OUTDIR"""
import pathlib, random, struct, sys, zipfile, zlib
version, out = sys.argv[1], pathlib.Path(sys.argv[2])
root = pathlib.Path(__file__).resolve().parent.parent
src = root / 'shaderpack'
G, F = 'gbuffers', 'forward'
PROGRAMS = {
    'gbuffers_skybasic': ('nothing', []), 'gbuffers_skytextured': ('nothing', []), 'gbuffers_clouds': ('nothing', []),
    'gbuffers_basic': (F, ['NOTEX']), 'gbuffers_line': (F, ['NOTEX', 'UNLIT 0.8']), 'gbuffers_textured': (F, []), 'gbuffers_textured_lit': (F, []),
    'gbuffers_terrain': (G, ['TERRAIN']), 'gbuffers_block': (G, []), 'gbuffers_block_translucent': (F, []),
    'gbuffers_entities': (G, ['ENTITY']), 'gbuffers_entities_translucent': (F, ['ENTITY']), 'gbuffers_entities_glowing': (G, ['ENTITY']),
    'gbuffers_hand': (G, ['HAND']), 'gbuffers_hand_water': (F, []), 'gbuffers_particles': (G, ['PARTICLE']), 'gbuffers_particles_translucent': (F, ['PARTICLE']),
    'gbuffers_weather': (F, ['WEATHER']), 'gbuffers_lightning': (F, ['NOTEX', 'UNLIT 12.0']),
    'gbuffers_spidereyes': (F, ['UNLIT 2.5']), 'gbuffers_beaconbeam': (F, ['UNLIT 3.0']), 'gbuffers_armor_glint': (F, ['UNLIT 0.6']),
    'gbuffers_water': ('water', []), 'shadow': ('shadow', []),
    'prepare': ('atmosphere', []), 'deferred': ('clouds', []), 'deferred1': ('occlusion', []),
    'deferred2': ('denoise', ['STEP 1']), 'deferred3': ('denoise', ['STEP 2']), 'deferred4': ('denoise', ['STEP 4']), 'deferred5': ('denoise', ['STEP 7']),
    'deferred6': ('lighting', []), 'deferred7': ('reflections', []),
    'composite': ('fog', []), 'composite1': ('taa', []), 'composite2': ('lens', []), 'composite3': ('bloom', []), 'composite4': ('exposure', []), 'final': ('final', []),
}


def noise_png(size=256):
    """Random lattice for the shaders' noise: green is red moved by (37, 17), which gives 3D noise from one fetch."""
    rnd = random.Random(2035)
    red = [[rnd.randrange(256) for _ in range(size)] for _ in range(size)]
    rows = b''.join(b'\0' + bytes(v for x in range(size) for v in (red[y][x], red[(y + 17) % size][(x + 37) % size], 0)) for y in range(size))
    chunk = lambda kind, data: struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))
    return b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', size, size, 8, 2, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(rows, 9)) + chunk(b'IEND', b'')


files = {}
for p in sorted((src / 'shaders').rglob('*')):
    if p.is_file():
        files['shaders/' + p.relative_to(src / 'shaders').as_posix()] = p.read_bytes()
for folder, define in (('', None), ('world-1/', 'NETHER'), ('world1/', 'END')):
    for name, (program, flags) in PROGRAMS.items():
        for ext, stage in (('vsh', 'VSH'), ('fsh', 'FSH')):
            lines = ['#version 330 compatibility', '#define ' + stage] + (['#define ' + define] if define else []) + ['#define ' + f for f in flags]
            files[f'shaders/{folder}{name}.{ext}'] = ('\n'.join(lines + [f'#include "/program/{program}.glsl"', ''])).encode()
    files[f'shaders/{folder}shadowcomp.csh'] = ('\n'.join(['#version 430', '#extension GL_ARB_shading_language_packing : enable'] + ([f'#define {define}'] if define else []) + ['#include "/program/flood.glsl"', ''])).encode()
files['shaders/tex/noise.png'] = noise_png()
files['shaders/tex/noise.png.mcmeta'] = b'{"texture": {"blur": true, "clamp": false}}\n'
files['LICENSE'] = (root / 'LICENSE').read_bytes()
out.mkdir(parents=True, exist_ok=True)
target = out / f'AURORA-Shaders-{version}.zip'
with zipfile.ZipFile(target, 'w', zipfile.ZIP_DEFLATED) as z:
    for name in sorted(files):
        info = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0)); info.compress_type = zipfile.ZIP_DEFLATED; info.external_attr = 0o644 << 16
        z.writestr(info, files[name])
print(target)
