"""One of the people who are in town like players, set on LabA in the open street:  python rover.py out.png [seconds]"""
import sys, time, re, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); out = sys.argv[1]; secs = float(sys.argv[2]) if len(sys.argv) > 2 else 18; log = lab.LAB / 'server/out.log'
def ask(cmd, wait=.4):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
lab.say('gamemode survival LabA'); lab.say('effect clear LabA'); lab.say('time set 4000'); lab.say('execute in kata_core:town run tp LabA -30 65 -129 90 5'); time.sleep(9)
txt = ask('kata rovers', 1); who = re.findall(r'INFO\]: (\S+ \S+) (-?\d+), (-?\d+), (-?\d+) ', txt); assert who, txt
n = min(who, key=lambda q: (int(q[1]) + 30) ** 2 + (int(q[3]) + 129) ** 2); print(n); lab.say(f'execute in kata_core:town run tp @e[type=kata_core:dummy,name="{n[0]}",limit=1] -44 65 -129'); time.sleep(.6); lab.say(f'execute as LabA run kata rovers {n[0]}'); got = []
for i in range(6):
    time.sleep(secs / 6); got.append(cv2.resize(still.grab(h), (900, 506))); r = ask('kata rovers'); print(next((l[33:] for l in r.split('\n') if n[0] in l), 'gone'), '|', ask('data get entity LabA Health').strip()[-8:])
cv2.imwrite(out, np.vstack([np.hstack(got[i:i + 2]) for i in range(0, 6, 2)]))
