"""Clears the ground the city's places stand on in the lab's town, and builds them again:  python place.py [name ...] (all of those below if none)"""
import sys, time
import lab
AT = dict(home_tiled=(1000, 64, 1040), home_modern=(1025, 64, 1040), home_corner=(1056, 64, 1040), street_asahina=(1000, 64, 1000), dojo_lake=(1000, 64, 1100), mall_hinata=(1100, 64, 1000), works_higashi=(1100, 64, 1060),
    neon_gate=(1000, 64, 1200), office_block=(1100, 64, 1200), bath_park=(1190, 64, 1200), building_site=(1264, 64, 1200), canal_side=(1000, 64, 1275), harbour=(1090, 64, 1275), station_yard=(1196, 64, 1275), school_main=(1000, 64, 1355), school_wing=(1082, 64, 1355), school_grounds=(1152, 64, 1355), home_lanes=(1252, 64, 1355), forest_arena=(1000, 64, 1450), forest_road=(1138, 64, 1450), old_slope=(1190, 64, 1450), festival=(1250, 64, 1450), border_ridge=(1000, 64, 1620), border_cliff=(1074, 64, 1620), border_sea=(1148, 64, 1620), border_wood=(1222, 64, 1620), border_rail=(1296, 64, 1620))
def bounds(name):
    runs = (lab.REPO / f'kata-mod/src/main/resources/city/{name}.txt').read_text(encoding='utf8').split('\n\n', 1)[1].split('\n')
    r = [list(map(int, l.split())) for l in runs if l.strip()]
    return min(a[2] for a in r), max(a[2] + a[3] - 1 for a in r), max(a[0] for a in r), min(a[1] for a in r), max(a[1] for a in r)
def place(name, at):
    x0, x1, y1, z0, z1 = bounds(name); X, Y, Z = at; w = 'execute in kata_core:town run '
    lab.say(w + f'forceload add {X + x0} {Z + z0} {X + x1} {Z + z1}'); time.sleep(.5); step = max(1, 32000 // ((y1 + 14) * (z1 - z0 + 3)))
    for x in range(x0 - 1, x1 + 2, step): lab.say(w + f'fill {X + x} {Y + 1} {Z + z0 - 1} {X + min(x + step - 1, x1 + 1)} {Y + y1 + 12} {Z + z1 + 1} air')
    lab.say(w + f'kata place {name} {X} {Y} {Z}')
if __name__ == '__main__':
    for n in sys.argv[1:] or AT: place(n, AT[n]); time.sleep(.3)
