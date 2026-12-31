"""Compares every mixin hook with a Minecraft jar before launching. Usage: check_mixins.py SOURCES REFERENCE_JAR TARGET_JAR (needs javap)"""
import pathlib, re, subprocess, sys
src, ref, tgt = sys.argv[1:4]
cache = {}
def members(jar, cls):
    if (jar, cls) not in cache:
        out = subprocess.run(['javap', '-p', '-s', '-cp', jar, cls], capture_output=True, text=True).stdout.splitlines()
        found, short = {}, cls.split('.')[-1]
        for a, b in zip(out, out[1:]):
            m = re.search(r'([\w$.]+)\(', a); d = b.strip().removeprefix('descriptor: ')
            if m: found.setdefault('<init>' if m.group(1) == cls.replace('$', '$') or m.group(1).split('.')[-1] == short else m.group(1), set()).add(d)
            elif b.strip().startswith('descriptor'): found.setdefault('field ' + a.strip().rstrip(';').split()[-1], set()).add(d)
        cache[jar, cls] = found
    return cache[jar, cls]
def arity(desc): return len(re.findall(r'\[*(?:L[^;]+;|[BCDFIJSZ])', desc[1:desc.index(')')]))
bad = 0
for f in sorted(pathlib.Path(src).rglob('*Mixin.java')):
    s = f.read_text()
    imports = {i.split('.')[-1]: i for i in re.findall(r'^import ([\w.]+);', s, re.M)}
    head = re.search(r'@Mixin\((.*?)\)\n', s, re.S)
    if not head: continue
    classes = re.findall(r'targets = "([^"]+)"', head.group(1)) or [imports.get(c, c) for c in re.findall(r'(\w+)\.class', head.group(1))]
    for cls in classes:
        old, new = members(ref, cls), members(tgt, cls)
        if not new: print(f'{f.stem}: class {cls} missing'); bad += 1; continue
        for spec in dict.fromkeys(re.findall(r'method = "([^"]+)"', s)):
            name, _, desc = spec.partition('('); name = name.rstrip('*')
            if not name: continue
            if name not in new: print(f'{f.stem}: {cls.split(".")[-1]}.{name} missing'); bad += 1
            elif desc and '(' + desc not in new[name]: print(f'{f.stem}: {name}({desc}\n      now {sorted(new[name])}'); bad += 1
            elif not desc and new[name] != old.get(name): print(f'{f.stem}: {name} differs\n      was {sorted(old.get(name, []))}\n      now {sorted(new[name])}')
        for name, params in re.findall(r'@WrapMethod\(method = "([\w$]+)"\)\s+private \S+ [\w$]+\((.*?),? ?Operation<', s, re.S):
            counts = {arity(d) for d in new.get(name, [])}
            mine = 0 if not params.strip() else len(re.sub(r'<[^<>]*>', '', re.sub(r'<[^<>]*>', '', params)).split(','))
            if mine not in counts: print(f'{f.stem}: wrapper of {name} takes {mine} arguments\n      now {sorted(new.get(name, []))}'); bad += 1
        for spec in re.findall(r'@Shadow.*?\n\s+(?:[\w@]+\s+)*?[\w<>?\[\].@ ]+ (\w+)(;|\()', s):
            key = spec[0] if spec[1] == '(' else 'field ' + spec[0]
            if key not in new: print(f'{f.stem}: shadow {key} missing in {cls.split(".")[-1]}'); bad += 1
            elif old.get(key) and new[key] != old[key]: print(f'{f.stem}: shadow {key} differs\n      was {sorted(old[key])}\n      now {sorted(new[key])}')
    for t in dict.fromkeys(re.findall(r'target = "L([\w/$]+);([\w$<>]+)([(:][^"]*)"', s)):
        cls, name, desc = t[0].replace('/', '.'), t[1], t[2].lstrip(':')
        if cls.startswith('java.'): continue
        got = members(tgt, cls).get(name if '(' in desc else 'field ' + name)
        if not got or desc not in got: print(f'{f.stem}: call {cls.split(".")[-1]}.{name}{desc}\n      now {sorted(got) if got else None}'); bad += 1
print(bad, 'problems'); sys.exit(bool(bad))
