"""The end of the dream out of the eyes of whoever's under, as the game does it (client DreamView.camera, MOUNTED), filmed from a replay:
python eyes.py <replay.mcpr as filmed> <top id> <under id> <slam started, s> <out folder> [draft]"""
import json, math, pathlib, re, sys, time
import numpy as np
HERE = pathlib.Path(__file__).resolve().parent; sys.path[:0] = [str(HERE.parent), str(HERE)]
import lab, replay, tape, trailer
rep, top, under, t0, out = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), float(sys.argv[4]), pathlib.Path(sys.argv[5]); draft = 'draft' in sys.argv
SINCE, LONG, LEAD = 2.1, 1.95, 2.7 # (mounted: 11 ticks after the slam's blow; from before it began, or the game wouldn't know of it)
NEAR = {2: 34, 1: 20, 3: 14, 6: 14, 4: 13, 7: 13, 5: 14, 8: 14}
ease = lambda k: (lambda k: k * k * (3 - 2 * k))(min(1, max(0, k)))
P = lambda q: str(pathlib.Path(q).resolve()).replace('\\', '/')
T = tape.Tape(rep); a, b = T.at(top, t0 * 1000 - 50), T.at(under, t0 * 1000 - 50); d = np.array([b[0] - a[0], 0, b[2] - a[2]]); fwd = d / np.linalg.norm(d); spot = np.array(a[:3]) + fwd * 1.42; spot[1] = round(a[1]); side = np.array([-fwd[2], 0, fwd[0]])
print('spot', spot.round(2), 'way', fwd.round(2))
def shoot(name, lines):
    f = out / (name + '.txt'); (out / name).mkdir(parents=True, exist_ok=True); [q.unlink() for q in (out / name).rglob('*.png')]; f.write_text('\n'.join([f'out {P(out / name)}/f'] + lines)); log = lab.LAB / 'LabA/client.log'; said = lambda: (lambda q: q.count('Filmed: ') + q.count("couldn't be filmed"))(log.read_text(errors='ignore')); n = said(); r = replay.order('shoot ' + P(f)); t = time.time()
    while said() == n:
        if time.time() - t > 500: sys.exit('never finished')
        time.sleep(.4)
    return sorted((out / name).rglob('*.png'), key=lambda q: (len(q.stem), q.stem))
start = round((t0 + SINCE - LEAD) * 1000); ms = round((LEAD + LONG) * 1000); times = [f'time 0 {start}', f'time {ms} {start + ms}', f'hide {under}']
def fresh():
    import subprocess
    subprocess.run(['taskkill', '/PID', (lab.LAB / 'LabA/pid').read_text().strip(), '/F'], capture_output=True); (HERE / '.open').unlink(missing_ok=True); time.sleep(1); trailer.ready(rep) # (going back in one it's already played leaves what was there)
c = spot + side * 3 + [0, -.4, 0]; yaw = math.degrees(math.atan2(side[0], -side[2]))
if 'again' not in sys.argv: fresh(); shoot('look', ['size 270 480 60', f'near {top}', f'log {P(out / "parts.log")}'] + times + [f'cam {k} {c[0]:.3f} {c[1]:.3f} {c[2]:.3f} {yaw:.2f} 10 0' for k in (0, ms)])
F = [dict((int(j), np.array([float(x), float(y), float(z)])) for j, x, y, z in re.findall(r'joint (\d) (\S+) (\S+) (\S+)', q)) for q in (out / 'parts.log').read_text().split('frame ')[1:]]; print(len(F), 'frames of it,', len(F[-1]), 'parts')
n = round(ms / 1000 * 60); part = lambda i: F[min(len(F) - 1, round(i / n * (len(F) - 1)))]
eye = look = None; keys = []; dt = 1 / 60
for i in range(n + 1):
    t = i / 60 - LEAD; q = part(i); up = .34; gone = .72
    for j, r in NEAR.items():
        if j not in q: continue
        v = q[j] - spot; al = v @ fwd; of = v @ v - v[1] ** 2 - al * al + (v[1] - up) ** 2; r = (.16 if j in (5, 8) else .34) + r / 100
        if r * r > of: gone = max(gone, al + math.sqrt(r * r - of))
    e = spot + fwd * min(gone, 1.15) + [0, up, 0]; f = q[2] + [0, .5 * ease((t - .5) / .6), 0]; fight = ease((t - .7) / .4); heave = max(0, math.sin(t * 7.3)) * fight; e = e + [0, .07 * heave, 0]; f = f + side * .14 * math.sin(t * 11) * fight - [0, .12 * heave, 0]
    if t <= 0 or eye is None: eye, look = e, f
    else: back = (e - eye) @ fwd > 0; eye = eye + (e - eye) * (1 - math.exp(-dt * (30 if back else 6))); look = look + (f - look) * (1 - math.exp(-dt * 8))
    v = look - eye; yw = math.degrees(math.atan2(-v[0], v[2])); yw = yw if not keys else keys[-1][4] + (yw - keys[-1][4] + 180) % 360 - 180; keys.append((i * 1000 / 60, eye[0], eye[1] - 1.62, eye[2], yw, -math.degrees(math.atan2(v[1], math.hypot(v[0], v[2])))))
fresh(); p = shoot('eyes', [f'size {"270 480" if draft else "1080 1920"} 60', 'fov 80', 'smooth ' + ('NONE' if draft else 'X2')] + times + [f'cam {round(k[0])} ' + ' '.join(f'{x:.3f}' for x in k[1:]) + ' 0' for k in keys[::3]]); print(len(p), 'pictures; the first', round(LEAD * 60), 'are lead')
