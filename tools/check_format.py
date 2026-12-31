"""Formatting rules that matter here: no tabs, no trailing spaces, a final newline, sane line lengths. Usage: check_format.py"""
import pathlib, subprocess, sys
bad = 0
for name in subprocess.run(['git', 'ls-files', '-co', '--exclude-standard'], capture_output=True, text=True, check=True).stdout.splitlines():
    p = pathlib.Path(name)
    if p.suffix not in {'.java', '.py', '.gradle', '.json', '.fsh', '.vsh', '.glsl', '.properties', '.yml', '.md', '.lang'} or not p.is_file(): continue
    text = p.read_text('utf-8')
    if text and not text.endswith('\n'): print(f'{name}: no final newline'); bad += 1
    for n, line in enumerate(text.splitlines(), 1):
        if '\t' in line: print(f'{name}:{n}: tab'); bad += 1
        if line != line.rstrip() and p.suffix != '.md': print(f'{name}:{n}: trailing space'); bad += 1
        if p.suffix == '.java' and len(line) > 260: print(f'{name}:{n}: {len(line)} characters'); bad += 1
print('Formatting:', f'{bad} problems' if bad else 'clean'); sys.exit(bool(bad))
