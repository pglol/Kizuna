"""How far each strike extends, and for how long you can see it.  python extend.py [LabA|LabB|trace file]

LabA is the fighter's own screen, LabB the other player's. Asked: what the pose wanted; drawn: what was on screen
after the smoothing. Straight = the limb's end at over 0.95 of its full length from its root.
"""
import json, sys
from pathlib import Path
import numpy as np
import lab

LEG = ('kick', 'heel', 'crescent', 'dropkick', 'knee')

def rows(f):
    last = None; run = []
    for l in open(f, encoding='utf-8'):
        try: o = json.loads(l)
        except ValueError: continue
        if o.get('name') != 'LabA' or 'joints' not in o: continue
        m = o.get('move') if 'moveT' in o else None
        if last and (m != last[0] or o['moveT'] < last[1] - .05):
            yield last[0], run; run = []; last = None
        if not m: continue
        last = (m, o['moveT']); run.append(o)
    if run: yield last[0], run

def main(who='LabA'):
    f = Path(who) if who.endswith('.jsonl') else sorted((lab.LAB / who / 'kata_trace').glob('trace_*.jsonl'))[-1]
    print(f'{f.name} ({who})')
    for m, q in rows(f):
        if len(q) < 4: continue
        a, e, h = ('HIP', 'K', 'F') if any(w in m for w in LEG) else ('S', 'E', 'H')
        ext = {}
        for s in 'RL':
            r = []
            for o in q:
                j = {k: np.array(v) for k, v in o['joints'].items()}
                full = np.linalg.norm(j[s + a] - j[s + e]) + np.linalg.norm(j[s + e] - j[s + h]); d = j[s + h] - j[s + a]
                r.append((np.linalg.norm(d) / full, float(np.hypot(d[0], d[2]) / full)))
            ext[s] = np.array(r)
        asked = [i['limb'][0] for o in q for i in o.get('ik', []) if i['of'] == o['id'] and i['limb'].endswith('LEG' if a == 'HIP' else 'ARM')]
        s = max('RL', key=asked.count) if asked and a != 'HIP' else max('RL', key=lambda s: np.ptp(ext[s][:, 1]))
        out, t = ext[s][:, 1], np.array([o['moveT'] for o in q]); dt = np.array([min(o['dt'], .05) for o in q])
        i = int(out.argmax()); yaw = [o['bones']['CHEST']['e'][1] + o['bones']['ROOT']['e'][1] for o in q]
        vis = float(dt[(ext[s][:, 0] > .95) & (out > .75)].sum())
        print(f'{m:26}{s} out {out[i]:.2f} straight {ext[s][i, 0]:.2f} at {t[i]:.2f}s; seen straight {vis * 1000:4.0f} ms of {t[-1] * 1000:4.0f}; body turn {max(yaw) - min(yaw):3.0f}; {1 / np.median(dt):.0f} fps')

if __name__ == '__main__': main(*sys.argv[1:])
