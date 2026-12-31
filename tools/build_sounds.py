"""Synthesises AURORA's interface sounds from scratch. Usage: build_sounds.py OUTDIR (needs ffmpeg with libvorbis)."""
import math, os, random, struct, subprocess, sys, wave
out = sys.argv[1]; os.makedirs(out, exist_ok=True); R = 48000; random.seed(7)
def render(name, seconds, voice):
    n = int(R * seconds); s = [voice(i / R) for i in range(n)]
    k = int(R * .004)
    for i in range(k): s[i] *= i / k; s[-1 - i] *= i / k
    peak = max(map(abs, s)); tmp = os.path.join(out, name + '.wav')
    with wave.open(tmp, 'wb') as w:
        w.setparams((1, 2, R, 0, 'NONE', '')); w.writeframes(b''.join(struct.pack('<h', int(x / peak * 15000)) for x in s))
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', tmp, '-map_metadata', '-1', '-fflags', '+bitexact', '-c:a', 'libvorbis', '-q:a', '4', os.path.join(out, name + '.ogg')], check=True)
    os.remove(tmp)
sine = lambda f, t: math.sin(math.tau * f * t)
def tap(f, decay, body=.35):
    return lambda t: sine(f * (1 + .22 * math.exp(-t * 260)), t) * math.exp(-t * decay) + body * sine(f * .5, t) * math.exp(-t * decay * .8) + .10 * random.uniform(-1, 1) * math.exp(-t * 900)
def glide(a, b, decay):
    return lambda t: (sine(a + (b - a) * min(1, t / .09) * .5, t) + .4 * sine((a + (b - a) * min(1, t / .09) * .5) * 1.5, t)) * min(1, t / .012) * math.exp(-t * decay)
render('click', .09, tap(980, 75)); render('toggle', .11, tap(1240, 55, .2)); render('open', .20, glide(420, 660, 20)); render('close', .17, glide(620, 400, 24))
