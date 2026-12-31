"""One shot of the replay that's open, to pictures (and a line a frame of where every body is).  python shoot.py <out folder> <from ms> <length ms> <w> <h> <fps> <x y z yaw pitch> [more of x y z yaw pitch: spread evenly along it] [speed=.5]
look=x,y,z in place of the angles: write `x y z @ lx ly lz`."""
import math, shutil, sys, time
from pathlib import Path
import lab, replay
def angles(a, b):
    dx, dy, dz = (b[i] - a[i] for i in range(3)); return math.degrees(math.atan2(-dx, dz)), -math.degrees(math.atan2(dy, math.hypot(dx, dz)))
def shoot(out, t0, long, w, h, fps, cams, speed=1., wait=300):
    """cams: (share of the shot, x, y, z, yaw, pitch[, roll]); long: ms of the replay it covers."""
    out = Path(out); shutil.rmtree(out, True) if (out / 'shot.txt').exists() else None; out.mkdir(parents=True, exist_ok=True); L = long / speed; last = None; rows = []
    for c in cams:
        yaw = c[4]
        if last is not None: yaw = last + (yaw - last + 180) % 360 - 180
        last = yaw; rows.append(f'cam {round(c[0] * L)} {c[1]:.3f} {c[2]:.3f} {c[3]:.3f} {yaw:.2f} {c[5]:.2f} {c[6] if len(c) > 6 else 0}')
    if len(rows) == 1: rows.append(rows[0].replace('cam 0 ', f'cam {round(L)} '))
    f = out / 'shot.txt'; P = lambda q: str(q.resolve()).replace('\\', '/')
    f.write_text('\n'.join([f'log {P(out)}/who.txt', f'out {P(out)}/f', f'size {w} {h} {fps}', f'time 0 {t0}', f'time {round(L)} {t0 + long}'] + rows))
    log = lab.LAB / 'LabA' / 'client.log'; n = log.read_text(errors='ignore').count('Filmed: ') + log.read_text(errors='ignore').count("couldn't be filmed"); print(replay.order('shoot ' + P(f))); t = time.time()
    while time.time() - t < wait:
        s = log.read_text(errors='ignore')
        if s.count('Filmed: ') + s.count("couldn't be filmed") > n: return time.time() - t
        time.sleep(.5)
    return None
if __name__ == '__main__':
    a = [q for q in sys.argv[1:] if '=' not in q]; o = dict(q.split('=') for q in sys.argv[1:] if '=' in q); v = list(map(float, a[6:])); k = [v[i:i + 5] for i in range(0, len(v), 5)]
    print(shoot(a[0], int(a[1]), int(a[2]), int(a[3]), int(a[4]), int(a[5]), [(i / max(1, len(k) - 1), *c) for i, c in enumerate(k)], float(o.get('speed', 1))))
