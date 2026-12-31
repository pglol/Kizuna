"""How often a mugger comes at somebody walking the town: LabA's put down by one alley after another, 7 blocks off and then 3:  python alleys.py [seconds]"""
import re, sys, time, random
import lab
log = lab.LAB / 'server/out.log'; end = time.time() + float(sys.argv[1] if len(sys.argv) > 1 else 90); seen = came = 0
def ask(cmd, wait=.3):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
ask('gamemode survival LabA'); ask('effect give LabA resistance 600 4 true'); gone = set(); out = 0
while time.time() < end:
    x, z = random.randint(-180, 90), random.randint(-230, 40)
    ask('gamemode spectator LabA', .05); ask(f'execute in kata_core:town run tp LabA {x} 90 {z}'); time.sleep(1.6); all = re.findall(r': (\S+ \S+) (-?\d+), (-?\d+), (-?\d+) (waiting)', ask('execute in kata_core:town run kata muggers', .4)); out += 1
    all = [q for q in all if q[0] not in gone]
    if not all: continue
    n, mx, my, mz, _ = all[0]; gone.add(n); s = f'@e[type=kata_core:dummy,name="{n}",limit=1]'
    ask('gamemode survival LabA', .05)
    for off in (7.5, 3):
        ask(f'execute in kata_core:town as {s} at @s run tp LabA ^ ^ ^{off}', 2.4); now = re.findall(re.escape(n) + r' \S+ \S+ \S+ ([a-z ]+),', ask('execute in kata_core:town run kata muggers', .4)); at = now[-1] if now else 'gone'; print(f'{n} {off} blocks off: {at}', flush=True)
        if at != 'waiting': came += 1; break
    seen += 1
print(f'{out} places looked at, {seen} muggers walked up to, {came} came')
