"""Films a drill in looks of your choosing, whatever the deck: python looks.py <run> <drill> [part=look,part=look ...] [another ...]
Parts: stance strikes dodge trail impact, or all. Looks: classic brawler whirlwind heavenly (dodge: vanish too)."""
import json, sys
import lab, session
PARTS = ('stance', 'strikes', 'dodge', 'trail', 'impact')

def put(pick):
    d = dict.fromkeys(PARTS, 'classic')
    for w in pick.split(','):
        k, v = w.split('=')
        for p in PARTS if k == 'all' else (k,): d[p] = v
    (lab.LAB / 'LabA/config/kizuna/kata_look.json').write_text(json.dumps(d))
    (lab.LAB / 'LabA/kata_trace/command').write_text('deck')

run, drill, picks, names = sys.argv[1], sys.argv[2], sys.argv[3:], []
for i, q in enumerate(picks):
    n = f'{drill}#{q}'; names.append(n)
    session.DRILLS[n] = session.DRILLS[drill]
    for s in (session.MOB, session.SOLO, session.HIGH):
        if drill in s: s.add(n)
    session.BEFORE[n] = (lambda q: lambda: put(q))(q)
session.main(run, names)
