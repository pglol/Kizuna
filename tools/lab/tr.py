"""Where the player went, tick by tick:  python tr.py <from> <to> [run back: 0 latest, 1 the one before]"""
import json, glob, os, sys
t0, t1 = map(float, sys.argv[1:3]); f = sorted(glob.glob(os.path.expanduser('~') + '/kata-lab/LabA/kata_trace/trace*'), key=os.path.getmtime)[-1 - int((sys.argv + ['0'])[3])]
last = None
for l in open(f):
    if '"who":"me"' not in l: continue
    try: j = json.loads(l)
    except ValueError: continue
    t = j['ms'] / 1000
    if 'pos' in j and t0 < t < t1 and (last is None or t - last >= 0.049): last = t; print(round(t, 2), j['pos'], j['vel'], j['parkour']['mode'], 'ground' if j['ground'] else '')
