"""Looks for anything that must not be published. Usage: audit.py [--history] [JAR, ZIP or folder ...]
Checks tracked files, optionally all of git history, and the contents of archives: credentials, e-mail and private network
addresses, personal paths, unexpected binary files, and files that belong to Minecraft."""
import io, pathlib, re, subprocess, sys, zipfile
RULES = {
    'private key': rb'-----BEGIN [A-Z ]*PRIVATE KEY',
    'token': rb'\b(?:gh[pousr]_[A-Za-z0-9]{30,}|github_pat_\w{30,}|sk-[A-Za-z0-9_-]{24,}|AKIA[0-9A-Z]{16}|xox[abprs]-[\w-]{10,}|mrp_\w{30,}|eyJ[\w-]{20,}\.eyJ[\w-]{20,})',
    'assigned secret': rb'(?i)(?:password|passwd|secret|api_?key|access_?token)["\']?\s*[:=]\s*["\'][^"\'\s${]{8,}["\']',
    'e-mail address': rb'[\w.+-]+@(?!example\.|users\.noreply)[\w-]+\.(?:com|net|org|io|dev|me|de|uk)\b',
    'personal path': rb'(?:/home/|/Users/|C:\\\\?Users\\\\?)(?!user\b|you\b|name\b|USERNAME)[\w.-]+',
    'private address': rb'\b(?:192\.168|10\.\d{1,3}|172\.(?:1[6-9]|2\d|3[01]))\.\d{1,3}\.\d{1,3}\b',
}
ALLOWED_MAIL = {b'noreply@anthropic.com'}
BINARY_OK = re.compile(r'(assets/aurora/(font/aurora_\w+\.ttf|icon\.png|textures/particle/\w+\.png|sounds/\w+\.ogg)|docs/images/[\w-]+\.(png|webp|gif|jpg)|shaders/tex/noise\.png|gradle/wrapper/gradle-wrapper\.jar|\.class|\.jar)$')
MOJANG = re.compile(r'(^|/)(net/minecraft/|com/mojang/|assets/minecraft/(textures|models|sounds|blockstates|shaders)/)')
found = []
# The companion resource pack replaces game textures, so its paths are the game's. Its contents must be exactly what our generator draws.
def drawn_by_us():
    import importlib.util
    spec = importlib.util.spec_from_file_location('pack', pathlib.Path(__file__).with_name('build_resourcepack.py')); pack = importlib.util.module_from_spec(spec); spec.loader.exec_module(pack)
    return pack.files()
def scan(where, name, data):
    if MOJANG.search(name): found.append((where, name, 'path belongs to Minecraft'))
    if b'\0' in data[:4096] and not BINARY_OK.search(name): found.append((where, name, 'unexpected binary file'))
    if name.endswith(('tools/audit.py',)): return
    for label, rule in RULES.items():
        for m in re.finditer(rule, data):
            if m.group(0) not in ALLOWED_MAIL: found.append((where, name, f'{label}: {m.group(0)[:60].decode("utf-8", "replace")}'))
def archive(where, data):
    ours = drawn_by_us() if where.startswith('aurora-resource-enhancements-') else {}
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for i in z.infolist():
            if i.is_dir(): continue
            body = z.read(i)
            if ours.get(i.filename) == body: continue
            scan(where, i.filename, body)
            if i.filename.endswith('.jar') and 'wrapper' not in i.filename: archive(f'{where}!{i.filename}', body)
git = lambda *a: subprocess.run(['git', *a], capture_output=True, check=True).stdout
count = 0
for name in git('ls-files', '-co', '--exclude-standard').decode().splitlines():
    if pathlib.Path(name).is_file(): scan('tree', name, pathlib.Path(name).read_bytes()); count += 1
if '--history' in sys.argv:
    for line in git('rev-list', '--objects', '--all').decode().splitlines():
        sha, _, name = line.partition(' ')
        if name and git('cat-file', '-t', sha).strip() == b'blob': scan('history ' + sha[:8], name, git('cat-file', 'blob', sha)); count += 1
    for line in set(git('log', '--all', '--format=%an <%ae>%n%cn <%ce>').decode().splitlines()): print('  commit identity:', line)
    scan('history', 'commit messages', git('log', '--all', '--format=%B'))
for arg in [a for a in sys.argv[1:] if not a.startswith('--')]:
    p = pathlib.Path(arg)
    for f in sorted(p.iterdir()) if p.is_dir() else [p]:
        if f.suffix in ('.jar', '.zip'): archive(f.name, f.read_bytes()); count += 1
for w, n, why in found: print(f'{w}: {n}: {why}')
print(f'Audit: {count} files, {len(found)} findings'); sys.exit(bool(found))
