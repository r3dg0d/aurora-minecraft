"""Builds every release file into dist/ and writes checksums. Publishes nothing. Usage: package_release.py [--no-build]"""
import hashlib, pathlib, re, shutil, subprocess, sys
root = pathlib.Path(__file__).resolve().parent.parent
version = re.search(r'^mod_version=(.+)$', (root / 'gradle.properties').read_text(), re.M).group(1)
targets = re.findall(r"^    '([\d.]+)': \[minecraft:", (root / 'gradle/versions.gradle').read_text(), re.M)
dist = root / 'dist'; shutil.rmtree(dist, ignore_errors=True); dist.mkdir()
for mc in targets:
    if '--no-build' not in sys.argv: subprocess.run([shutil.which('gradle') or './gradlew', 'build', f'-Pmc={mc}', '-q', '--console=plain'], cwd=root, check=True)
    libs = root / 'build' / mc / 'libs'; name = f'aurora-{version}+mc{mc}'
    shutil.copy(libs / f'{name}.jar', dist)
    if mc == targets[0]: shutil.copy(libs / f'{name}-sources.jar', dist)
subprocess.run([sys.executable, 'tools/build_shaderpack.py', version, str(dist)], cwd=root, check=True)
subprocess.run([sys.executable, 'tools/build_resourcepack.py', version, str(dist)], cwd=root, check=True)
files = sorted(p for p in dist.iterdir() if p.suffix in ('.jar', '.zip'))
(dist / 'SHA256SUMS').write_text(''.join(f'{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}\n' for p in files))
subprocess.run([sys.executable, 'tools/audit.py', '--history', str(dist)], cwd=root, check=True)
print((dist / 'SHA256SUMS').read_text())
# One folder per site, holding exactly what belongs on each project page.
for site in ('modrinth', 'curseforge'):
    for p in files:
        kind = 'shaderpack' if 'Shaders' in p.name else 'resourcepack' if 'resource' in p.name else None if 'sources' in p.name else 'mod'
        if kind: (dist / site / kind).mkdir(parents=True, exist_ok=True); shutil.copy(p, dist / site / kind)
    shutil.copy(root / 'release' / f'{site}.md', dist / site / 'description.md')
(dist / 'github').mkdir()
for p in [*files, dist / 'SHA256SUMS']: shutil.move(p, dist / 'github')
