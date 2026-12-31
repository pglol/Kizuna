# What finishes a staircase indoors. A rail goes in the block over each step and faces the way the stairs climb, on their right (_l: on their left); it runs on unbroken from step to step. Plan.stair(rail=...) sets them.
def _slope(rail, post, x): return [dict(el(x, 13, -3.4, x + 2, 14.8, 19.4, rail), r=(45, (8, 14, 8)))] + [el(x + .5, 0 if z < 8 else -8, z, x + 1.5, 21.5 - z, z + 1, post) for z in (1.5, 5.5, 9.5, 13.5)]
for _k, _t, _rail, _post in (('stair_rail', 'Stair Rail', 'c:wood', 'c:dark'), ('stair_rail_steel', 'Steel Stair Rail', 'c:midgrey', 'c:midgrey')):
    prop(_k, _t, _slope(_rail, _post, 13.6), box=(14, 0, 0, 16, 16, 16), edge=True); prop(_k + '_l', _t + ', Left', _slope(_rail, _post, .4), box=(0, 0, 0, 2, 16, 16), edge=True)
# Round the opening above: the same rail on the level, along the back edge of its own block.
_flat = [el(0, 13.6, 13.6, 16, 15.4, 15.6, 'c:wood'), el(0, 0, 13.8, 16, .8, 15.4, 'c:wood')] + [el(x, .8, 14.1, x + 1, 13.6, 15.1, 'c:dark') for x in (1.5, 5.5, 9.5, 13.5)]
prop('stair_guard', 'Landing Rail', _flat, box=(0, 0, 13, 16, 16, 16), edge=True); prop('stair_guard_corner', 'Landing Rail, Corner', _flat + turn_e(_flat), box=(0, 0, 13, 16, 16, 16), more=((13, 0, 0, 16, 16, 16),), edge=True)
# The block between two storeys: boards to whoever's upstairs, a white ceiling to whoever's under it (put `downlight`, `strip_light` or `pendant` on that).
cube('house_floor', 'Boards over a White Ceiling', top='deck', side='plaster_white', bottom='plaster_white')
# Beside and over a door that stands in a wider opening. (A bare post or beam there leaves a strip you see through: Plan puts these in its place by itself.)
prop('door_post', 'Door Post, Boarded', [el(0, 0, 5, 16, 16, 12, 'wood_charred'), el(4, 0, 4, 12, 16, 13, 'c:brown')], box=(0, 0, 4, 16, 16, 13))
prop('door_head', 'Beam over a Door', [el(0, 9, 4, 16, 16, 13, 'c:brown'), el(0, 0, 5, 16, 9, 12, 'wood_charred')], box=(0, 0, 4, 16, 16, 13))
