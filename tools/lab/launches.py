"""How often the launcher (skyward kick) was followed by an air move, so it had launched.  python launches.py [trace]"""
import sys
import lab, extend
f = sys.argv[1] if len(sys.argv) > 1 else sorted((lab.LAB / 'LabA' / 'kata_trace').glob('trace_*.jsonl'))[-1]
ms = [m.split(':')[1] for m, q in extend.rows(f)]; ms = [m for i, m in enumerate(ms) if not i or m != ms[i - 1]]
n = [ms[i + 1] if i + 1 < len(ms) else '-' for i, m in enumerate(ms) if m == 'skyward_kick']
print(len(n), 'thrown,', sum(x in ('falling_petal', 'air_crescent', 'whirl_kick') for x in n), 'launched', n)
