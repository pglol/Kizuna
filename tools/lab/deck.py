"""Gives LabA a deck to test with (read when the client starts).
python deck.py front <opener> <link> <finisher> <heavy> back <...> [air <...>]    (- leaves a slot empty; or: starter)
Move ids as in kata_core/styles, e.g. taijutsu:front_kick; a slot only takes what the game lets it (opener first,
finisher third, front moves in front, back moves in back).   python deck.py style taijutsu|senpu|tenkyaku    (that style, standing in it, with its own moves)
The lab's own copy, never the installed one."""
import json, sys
import lab
f = lab.LAB / 'LabA' / 'config' / 'kizuna' / 'kata_deck.json'
OWN = {'taijutsu': 'front one_two rear_hook uppercut overhand back spinning_backfist back_kick - spinning_elbow air air_jab air_hook whirl_kick hammer_smash',
       'senpu': 'front gale_palm crescent_kick whirl_backfist cyclone_kick back turning_heel whip_backfist - reverse_crescent air falling_petal air_crescent tornado_kick meteor_heel',
       'tenkyaku': 'front rising_snap hien_kick somersault_heel flying_side_kick back tornado_hook butterfly_kick - kick_540 air air_snap air_corkscrew falling_moon meteor_dropkick'}
STYLE = 'taijutsu'
if sys.argv[1] == 'style':
    STYLE = sys.argv[2]
    sys.argv[1:] = [w if w in ('front', 'back', 'air', '-') else f'{STYLE}:{w}' for w in OWN[STYLE].split()]
if sys.argv[1] == 'starter': f.unlink(missing_ok=True)
else:
    rows, a = {'front': [None] * 4, 'back': [None] * 4, 'air': [None] * 4}, sys.argv[1:]
    for i in range(0, len(a), 5): rows[a[i]] = [None if x == '-' else x for x in a[i + 1:i + 5]]
    f.parent.mkdir(exist_ok=True)
    f.write_text(json.dumps({'style': STYLE, 'known': ['taijutsu', 'senpu', 'tenkyaku'], 'learned': sorted({m for r in rows.values() for m in r if m}), 'slots': [rows['front']] * 2 + [rows['back']] * 2 + [rows['air']]}))
print('deck set')
