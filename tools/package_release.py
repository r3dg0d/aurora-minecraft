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
files = sorted(p for p in dist.iterdir() if p.suffix in ('.jar', '.zip'))
(dist / 'SHA256SUMS').write_text(''.join(f'{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}\n' for p in files))
subprocess.run([sys.executable, 'tools/audit.py', '--history', str(dist)], cwd=root, check=True)
print((dist / 'SHA256SUMS').read_text())
