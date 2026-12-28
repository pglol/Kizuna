"""Gives LabA a deck to test with (read when the client starts).  python deck.py <light> <light> <heavy>   (or: starter)
Move ids as in kata_core/styles, e.g. taijutsu:front_kick; the lab's own copy, never the installed one."""
import json, sys
import lab
f = lab.LAB / 'LabA' / 'config' / 'kizuna' / 'kata_deck.json'
if sys.argv[1] == 'starter': f.unlink(missing_ok=True)
else:
    l1, l2, h = sys.argv[1:4]; row = [None, l1, l2, h]; f.parent.mkdir(exist_ok=True)
    f.write_text(json.dumps({'style': 'taijutsu', 'known': ['taijutsu', 'senpu', 'tenkyaku'], 'learned': [l1, l2, h], 'slots': [row, row, row, row]}))
print(f.exists() and f.read_text())
