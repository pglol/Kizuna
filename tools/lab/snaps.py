"""How smoothly each move reads on the other player's screen: python snaps.py [LabA|LabB]
Per strike: how far the body turns in all, and the biggest turn of the body and jump of the hips in a thirtieth of a second.
(Over about 60 degrees or 9 pixels a frame, it's seen as a snap, not a movement.)"""
import json, sys, numpy as np, lab
who = sys.argv[1] if len(sys.argv) > 1 else 'LabB'
f = sorted((lab.LAB / who / 'kata_trace').glob('trace_*.jsonl'))[-1]
def rot(e):
    x, y, z = np.radians(e); c, s = np.cos, np.sin
    return np.array([[c(z),-s(z),0],[s(z),c(z),0],[0,0,1]]) @ np.array([[c(y),0,s(y)],[0,1,0],[-s(y),0,c(y)]]) @ np.array([[1,0,0],[0,c(x),-s(x)],[0,s(x),c(x)]])
def report(m, q):
    if len(q) < 4: return
    out = []
    for a, b in zip(q, q[1:]):
        dt = max(b['dt'], .008); k = min(1, (1 / 30) / dt)
        R = rot(a['bones']['ROOT']['e']).T @ rot(b['bones']['ROOT']['e'])
        ang = np.degrees(np.arccos(np.clip((np.trace(R) - 1) / 2, -1, 1)))
        hip = np.linalg.norm(np.array(b['joints']['LHIP']) + b['joints']['RHIP'] - a['joints']['LHIP'] - a['joints']['RHIP']) / 2
        out.append((ang * max(k, 1 if dt > .02 else (1 / 30) / dt), hip * (1 / 30) / dt, b['moveT'], ang))
    o = np.array(out); i, j = o[:, 0].argmax(), o[:, 1].argmax()
    print(f"{m:28} turned {o[:, 3].sum():4.0f}; most in a frame {o[i, 0]:3.0f} deg at {o[i, 2]:.2f}s, hips {o[j, 1]:4.1f} px at {o[j, 2]:.2f}s{'   <-- snap' if o[i, 0] > 60 or o[j, 1] > 9 else ''}")
last, q = None, []
for l in open(f, encoding='utf-8'):
    try: o = json.loads(l)
    except ValueError: continue
    if o.get('name') != 'LabA' or 'joints' not in o: continue
    m = o.get('move') if 'moveT' in o else None
    if last and (m != last or o['moveT'] < q[-1]['moveT'] - .15): report(last, q); q = []
    last = m
    if m: q.append(o)
