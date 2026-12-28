"""Bot against bot bouts at speed, on mats in the sky over the town, timed from the server's log. No game window needed.
python bouts.py setup                                    (server stopped: marks the mats out)
python bouts.py <kind> <best of> <minutes> <level> <level> [rounds of mats]   kinds: official knockout ippon takedown"""
import json, re, statistics as st, sys, time
import lab
N, OUT = 8, lab.LAB / 'server/out.log'
def at(i): return -190 + (i % 4) * 48, 160 + (i // 4) * 48
if sys.argv[1] == 'setup':
    f = lab.LAB / 'server/town/kata_arenas.json'; had = [a for a in (json.loads(f.read_text()) if f.exists() else []) if not a['name'].startswith('sky')]
    f.write_text(json.dumps(had + [dict(name=f'sky{i}', kind='dojo', world='kata_core:town', x0=x, z0=z, x1=x + 17, z1=z + 17, y=201) for i in range(N) for x, z in [at(i)]])); print(f); raise SystemExit
kind, best, mins, la, lb = sys.argv[1:6]; times = int(sys.argv[6]) if len(sys.argv) > 6 else 1
D = 'execute in kata_core:town run '; rows = []
for i in range(N):
    x, z = at(i); lab.say(f'{D}forceload add {x - 8} {z - 8} {x + 26} {z + 26}'); lab.say(f'{D}fill {x - 8} 200 {z - 8} {x + 26} 200 {z + 26} stone')
time.sleep(1.5)
for _ in range(times):
    start = OUT.stat().st_size
    for i in range(N): lab.say(f'kata bout bots sky{i} {la} {lb} {kind} {best} {mins}')
    time.sleep(0.5); lab.say('tick sprint 20000'); t = time.time(); got = []
    while time.time() - t < 50 and len(got) < N:
        time.sleep(0.5)
        with OUT.open(errors='ignore') as f: f.seek(start); got = re.findall(r'Bout on (sky\d): kind \d, .*? (\d+)-(\d+) .*?, (.+?) to (AKA|AO|nobody), (\d+) s', f.read())
    lab.say('tick sprint stop'); rows += got; time.sleep(1.5 if len(got) == N else 0)
s = [int(r[5]) for r in rows]
print(kind, f'best of {best}, {mins} min, levels {la} v {lb}: {len(rows)} bouts')
if s: print('  last round, seconds: median', st.median(s), 'shortest', min(s), 'longest', max(s), '| won by', {h: sum(r[3] == h for r in rows) for h in {r[3] for r in rows}}, '| scores', ' '.join(f'{r[1]}-{r[2]}' for r in rows), '| aka/ao', sum(r[4] == 'AKA' for r in rows), sum(r[4] == 'AO' for r in rows))
