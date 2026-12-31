"""Assembles the AURORA shader pack: writes the per-dimension entry files and a reproducible zip. Usage: build_shaderpack.py VERSION OUTDIR"""
import pathlib, sys, zipfile
version, out = sys.argv[1], pathlib.Path(sys.argv[2])
root = pathlib.Path(__file__).resolve().parent.parent
src = root / 'shaderpack'
G = 'gbuffers'
PROGRAMS = {
    'gbuffers_basic': (G, ['NOTEX']), 'gbuffers_textured': (G, []), 'gbuffers_textured_lit': (G, []),
    'gbuffers_terrain': (G, ['TERRAIN']), 'gbuffers_block': (G, []), 'gbuffers_entities': (G, ['ENTITY']),
    'gbuffers_hand': (G, []), 'gbuffers_hand_water': (G, []), 'gbuffers_weather': (G, ['WEATHER']),
    'gbuffers_spidereyes': (G, ['UNLIT 1.8']), 'gbuffers_beaconbeam': (G, ['UNLIT 2.5']), 'gbuffers_armor_glint': (G, ['UNLIT 0.6', 'FIXED_POSITION']),
    'gbuffers_water': ('water', []), 'shadow': ('shadow', []), 'deferred': ('deferred', []),
    'composite': ('composite', []), 'composite1': ('bloom', []), 'final': ('final', []),
}
files = {}
for p in sorted((src / 'shaders').rglob('*')):
    if p.is_file():
        files['shaders/' + p.relative_to(src / 'shaders').as_posix()] = p.read_bytes()
for folder, define in (('', None), ('world-1/', 'NETHER'), ('world1/', 'END')):
    for name, (program, flags) in PROGRAMS.items():
        for ext, stage in (('vsh', 'VSH'), ('fsh', 'FSH')):
            lines = ['#version 330 compatibility', '#define ' + stage] + (['#define ' + define] if define else []) + ['#define ' + f for f in flags]
            files[f'shaders/{folder}{name}.{ext}'] = ('\n'.join(lines + [f'#include "/program/{program}.glsl"', ''])).encode()
files['LICENSE'] = (root / 'LICENSE').read_bytes()
out.mkdir(parents=True, exist_ok=True)
target = out / f'AURORA-Shaders-{version}.zip'
with zipfile.ZipFile(target, 'w', zipfile.ZIP_DEFLATED) as z:
    for name in sorted(files):
        info = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0)); info.compress_type = zipfile.ZIP_DEFLATED; info.external_attr = 0o644 << 16
        z.writestr(info, files[name])
print(target)
