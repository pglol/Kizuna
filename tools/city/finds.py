"""Where a weapon would really be left: in a dojo's racks, by the wall of its hall, in a club's store, on a workbench, on the desk of somebody who runs
the block, by a bed. Always indoors, always by something it has to do with; never on a street. For the town as people.py reads it:
city/town_ground.finds: sort, pose, zone, x y z (the free floor by it), facing (away from the wall or the furniture), height (of what it lies on)."""
import re, collections
from plan import STEP
import kit
H = kit.H
SORTS = { # sort: ((pose, zones, what it's by), ...)
    'rack': (('rack', 'dojo_|forest_arena', 'stand'),),
    'hall': (('lean', 'dojo_', 'stand|drum_taiko|bench|schoolmain_locker|bookcase'), ('top', 'dojo_', 'bench|drum|bookcase'),),
    'club': (('lean', 'school_main|school_wing', 'schoolmain_rack|schoolmain_locker|schoolwing_rack|schoolwing_lockers|crate_stack|crate_y_stack'),),
    'workshop': (('lean', 'building_site|station_yard|office_block|old_slope|street_asahina|bath_park|forest_arena', 'tool_wall|tool_chest|workbench|building_locker'), ('top', 'building_site|station_yard|office_block|old_slope|street_asahina|bath_park', 'workbench|tool_chest')),
    'hideout': (('top', 'neon_gate|harbour|building_site|office_block|forest_arena|station_yard|works_higashi', 'office_bossdesk|neon_cratetable|building_table|harbour_table|desk|forestarena_tagbox|forestarena_fold_table|station_table|crate|crate_y|sofa'),
        ('lean', 'neon_gate|harbour|building_site|office_block|works_higashi', 'office_bossdesk|neon_cratetable|building_table|harbour_table|sofa')),
    'bedroom': (('lean', 'home_', 'home_bed_head|home_kiddesk'), ('top', 'home_', 'desk|home_kiddesk')),
    'shrine': (('lean', 'dojo_tengu|festival|bath_park', 'festival_altar|festival_coinbox|festival_drum|bath_hokora|drum_taiko'),),
    'store': (('lean', 'harbour|works_higashi|building_site|festival|office_block', 'pallet_load|crate_stack|crate_y_stack|crate|drum'),),
    'forest': (('lean', 'forest_road|forest_arena', 'crate_stack|bookcase|bench|forestarena_shelf|pallet_load|tool_wall|workbench'),),
}
def find(at, own, can, tall, roofed):
    solid = lambda x, y, z: tall((x, y, z)) > .9
    def inside(c):
        x, y, z = c
        if not roofed((x, y - 1, z)): return False
        return sum(any(solid(x + a * k, y + 1, z + b * k) for k in range(1, 13)) for a, b in STEP.values()) == 4 or c[1] < 90 and own.get((x, z), '').startswith('dojo_') and sum(any(solid(x + a * k, y + 1, z + b * k) for k in range(1, 13)) for a, b in STEP.values()) >= 1
    out = []; n = collections.Counter()
    for (x, y, z), (name, f, *_) in sorted(at.items(), key=lambda q: H(q[0][0], q[0][2], 71 + q[0][1])):
        q = own.get((x, z))
        if not q: continue
        name = re.sub(r'_m[0-9a-f]{5}$|__\d+$', '', name)
        for sort, ways in SORTS.items():
            for pose, zones, what in ways:
                if not re.match(zones, q) or not re.fullmatch(what, name) or n[sort, pose, q] >= 8: continue
                T = tall((x, y, z)); by = [(d, (x + a, y, z + b)) for d, (a, b) in STEP.items() if (x + a, y, z + b) in can and not tall((x + a, y, z + b)) > .2]
                if not by or not inside(by[0][1]): continue
                if pose == 'rack': got = next(((c, d, 0) for d, c in by if d == f), None)
                elif pose == 'top': got = (by[0][1], by[0][0], T) if .4 < T <= 1 and tall((x, y + 1, z)) < .02 and (x, y + 1, z) not in at else None
                else: # the floor beside it, its back to a wall, and nothing on the wall there
                    got = None
                    for d, c in by:
                        for g, (a, b) in STEP.items():
                            w = c[0] + a, c[2] + b
                            if all(tall((w[0], y + k, w[1])) >= .99 for k in (0, 1)) and (c[0], y + 1, c[2]) not in at and re.sub('_m.*', '', at[w[0], y, w[1]][0]) != name and not any(s in at[w[0], y + k, w[1]][0] for k in (0, 1) for s in ('door', 'shelf', 'book', 'locker', 'rack', 'crate', 'cabinet')):
                                back = next(h for h, v in STEP.items() if v == (-a, -b)); got = got or (c, back, tall(c))
                if not got: continue
                c, d, h = got
                if any(o[1] != 'rack' and pose != 'rack' and abs(o[3] - c[0]) + abs(o[5] - c[2]) < 2 and o[4] == c[1] for o in out if o[0] == sort): continue
                n[sort, pose, q] += 1; out.append((sort, pose, q, *c, d, round(h, 2)))
    for s in SORTS: print(s, {p: {k[2]: v for k, v in n.items() if k[:2] == (s, p)} for p in ('rack', 'lean', 'top')})
    (kit.RES / 'city/town_ground.finds').write_text('\n'.join(' '.join(map(str, o)) for o in out) + '\n', encoding='utf8', newline='\n'); return out
if __name__ == '__main__':
    exec(open('people.py', encoding='utf8').read().split('# ---- seats, beds, stoves')[0]); find(at, own, can, tall, roofed)
