"""Draws the AURORA icon procedurally: an aurora curtain over a horizon in a rounded tile. Usage: build_icon.py OUT.png [SIZE]"""
import math, struct, sys, zlib
out, n = sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 256
def mix(a, b, t): return [x + (y - x) * t for x, y in zip(a, b)]
def smooth(a, b, x):
    t = max(0.0, min(1.0, (x - a) / (b - a))); return t * t * (3 - 2 * t)
rows = []
for py in range(n):
    row = bytearray([0])
    for px in range(n):
        u, v = (px + .5) / n, (py + .5) / n
        qx, qy, r = abs(u - .5) - .24, abs(v - .5) - .24, .23
        d = math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r
        a = 1 - smooth(-.7 / n, .7 / n, d)
        c = mix([.035, .045, .075], [.06, .11, .18], v)
        for base, amp, ph, hue, w in ((.60, .075, .4, (.32, .80, .74), .30), (.50, .06, 2.3, (.30, .55, .92), .34), (.40, .05, 4.1, (.62, .48, .88), .26)):
            edge = base + amp * math.sin(u * 5.2 + ph) + amp * .4 * math.sin(u * 11 + ph * 2)
            up = edge - v
            if up > -.02:
                g = smooth(-.02, .012, up) * math.exp(-max(up, 0) / w * 2.6) * (.78 + .22 * math.sin(u * 46 + ph * 3 + math.sin(u * 9)))
                c = [x + h * g * .8 for x, h in zip(c, hue)]
        hill = .775 + .035 * math.sin(u * 6.5 + 1) + .02 * math.sin(u * 14)
        k = smooth(-.6 / n, .6 / n, v - hill)
        c = mix(c, [.018, .026, .045], k)
        rim = 1 - smooth(0, 2.2 / n * (n / 128), abs(d + 1.6 / n * (n / 128)))
        c = [x + .16 * rim * (1 - v * .6) for x in c]
        row += bytes(int(max(0, min(1, x)) * 255 + .5) for x in (*c, a))
    rows.append(bytes(row))
def chunk(t, d): return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
open(out, 'wb').write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', n, n, 8, 6, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(b''.join(rows), 9)) + chunk(b'IEND', b''))
