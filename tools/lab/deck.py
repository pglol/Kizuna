"""Gives LabA a deck to test with (read when the client starts).
python deck.py front <opener> <link> <finisher> <heavy> back <...> [air <...>]    (- leaves a slot empty; or: starter)
Move ids as in kata_core/styles, e.g. taijutsu:front_kick; a slot only takes what the game lets it (opener first,
finisher third, front moves in front, back moves in back). The lab's own copy, never the installed one."""
import json, sys
import lab
f = lab.LAB / 'LabA' / 'config' / 'kizuna' / 'kata_deck.json'
if sys.argv[1] == 'starter': f.unlink(missing_ok=True)
else:
    rows, a = {'front': [None] * 4, 'back': [None] * 4, 'air': [None] * 4}, sys.argv[1:]
    for i in range(0, len(a), 5): rows[a[i]] = [None if x == '-' else x for x in a[i + 1:i + 5]]
    f.parent.mkdir(exist_ok=True)
    f.write_text(json.dumps({'style': 'taijutsu', 'known': ['taijutsu', 'senpu', 'tenkyaku'], 'learned': sorted({m for r in rows.values() for m in r if m}), 'slots': [rows['front']] * 2 + [rows['back']] * 2 + [rows['air']]}))
print('deck set')
