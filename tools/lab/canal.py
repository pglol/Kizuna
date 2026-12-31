"""Somebody dropped in the canal, and how long they take to be out of it:  python canal.py; then who's where, twice, ten seconds apart (anyone who hasn't moved)."""
import time, re, lab
log = lab.LAB / 'server/out.log'
def ask(cmd, wait=.35):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
who = lambda: dict(re.findall(r'INFO\]: (\S+ \S+) (-?\d+, -?\d+, -?\d+ [^\n]*)', ask('kata rovers', 1)))
ask('gamemode spectator LabA'); ask('execute in kata_core:town run tp LabA -84 72 -45 180 45'); time.sleep(14)
for n, at in list(zip(who(), ('-79 62 -66', '-74 62 -67')))[:2]:
    sel = f'@e[type=kata_core:dummy,name="{n}",limit=1]'; ask(f'execute in kata_core:town run tp {sel} {at}'); out = []
    for i in range(12): time.sleep(.6); out += re.findall(r'\[(-?\d+)\.\d*d, (-?\d+)\.\d*d, (-?\d+)', ask(f'data get entity {sel} Pos'))
    print(n, out)
a = who(); time.sleep(13); b = who(); print([(n, a[n]) for n in a if a[n] == b.get(n)] or 'everyone has moved', '|', b)
