"""Films scenes in the town (server and clients started with KATA_TOWN=1, after build.py town):  python town.py <run> <scene> [...]
A camera goes along with whoever's tagged star (LabA if nobody). Out: runs/<run>/raw.mp4 (left LabA's view, right the camera), a sheet each."""
import os
import json, math, sys, time
import cv2, numpy as np
import lab, play, session
say = session.say
D = 'execute in kata_core:town run '
STREET = (-43.5, 64, 0.5)  # between the school and the Budokan

def camera(dx=-2.4, dy=1.2, dz=-2.0):
    f = lab.LAB / 'server/town/datapacks/lab'; g = f / 'data/lab/function/cam.mcfunction'; g.parent.mkdir(parents=True, exist_ok=True)
    who = '@e[tag=star,limit=1]'
    g.write_text(f'execute as @e[tag=cam] at {who} run tp @s ~{dx} ~{dy} ~{dz} facing entity {who} eyes\nexecute unless entity {who} as @e[tag=cam] at LabA run tp @s ~{dx} ~{dy} ~{dz} facing entity LabA eyes\n')
    t = f / 'data/minecraft/tags/function/tick.json'; t.parent.mkdir(parents=True, exist_ok=True)
    t.write_text('{"values":["lab:cam"]}'); (f / 'pack.mcmeta').write_text('{"pack":{"pack_format":48,"description":"lab"}}')
    say('reload', 'datapack enable "file/lab"')

def go(x, y, z, yaw=0, pitch=0): say(D + f'tp LabA {x} {y} {z} {yaw} {pitch}')
def clean(): say('execute as LabA at LabA run kata crew clear', 'execute as LabA at LabA run kata ally clear', 'tag @e remove star', 'effect give LabA minecraft:instant_health 1 10 true')
def click(a, *way, then=0.2):
    for k in way: a.down(k)
    if way: a.wait(0.03)
    a.tap('left', s=0.04, then=0.03)
    for k in way: a.up(k)
    a.wait(then)

def jumped(a):
    """Four of a crew on LabA: beaten on a while, then the comeback, one to the next."""
    go(*STREET); a.wait(1.0); say('execute as LabA at LabA run kata crew sabi 4 1'); a.wait(3.2)
    say(D + 'damage LabA 9')  # worse for wear already
    for n in range(20):  # slips and clicks, then a held one
        if n % 3 == 0: a.down('a' if n % 2 else 'd'); a.tap('alt', s=0.05, then=0.12); a.up('a' if n % 2 else 'd'); a.wait(0.15)
        click(a, then=0.2); click(a, then=0.17)
        if n in (9, 14, 19): a.down('left'); a.wait(0.7); a.up('left'); a.wait(0.7)
    a.wait(0.6); clean()
def stand(a):
    """An NPC jumped by a crew, on its own: does it turn it round?"""
    go(STREET[0] - 9, 64, STREET[2], -90); a.wait(0.8); say('execute as LabA at LabA run kata ally'); a.wait(0.4)
    say('tag @e[tag=kata_ally] add star', D + 'tp @e[tag=star] -43.5 64 0.5', 'execute as LabA at LabA run kata crew tetsu 4 1 @e[tag=star,limit=1]'); a.wait(16); clean()
def walk(a):
    """Down the pavement past the school and the shops."""
    go(26, 64.5, 10.5, -90); a.wait(9); a.down('w'); a.wait(9); a.up('w'); a.wait(1)
def yard(a):
    go(-55.5, 64, -58, -20); a.wait(2.5); a.down('w'); a.wait(1.2); a.up('w'); a.wait(2)
def talk(a):
    """Up to the Budokan's steward, and a word."""
    go(-64.5, 64.5, 8.4, 0, 0); a.wait(3); a.tap('f', then=2.6); a.tap('1', then=0.2); a.wait(3); a.tap('1', then=1)
def cover(a):
    """Back to a wall in the street: along it, at its end, leaning out, along to the other end, then a low one."""
    camera(2.4, 1.0, -1.9); a.wait(2)  # (a reload holds the server up a moment)
    for top in (67, 65, 64):
        say(D + f'fill -48 64 3 -44 {top} 3 stone_bricks'); go(-46, 64, 2.4, 0, 5); a.wait(0.9); a.tap('q', then=0.6)
        if top < 67: a.down('right'); a.wait(1.4); a.up('right'); a.wait(0.4)
        a.down('a'); a.wait(1.6); a.up('a'); a.wait(0.3); a.down('right'); a.wait(1.0); a.turn(-60, s=0.4); a.wait(0.6); a.turn(60, s=0.4); a.up('right'); a.wait(0.5)
        if top == 67: a.down('d'); a.wait(2.4); a.up('d'); a.down('right'); a.wait(1.3); a.up('right'); a.wait(0.3)
        a.tap('q', then=0.4); say(D + 'fill -48 64 3 -44 67 3 air')
    camera()
def comeback(a):
    """Nearly beaten by four, then fought as a player would: each blow slipped as it comes, answered, a held one at full flow."""
    go(*STREET); a.wait(1.0); say('execute as LabA at LabA run kata crew sabi 4 2'); a.wait(3.6); say('gamerule naturalRegeneration false', D + 'damage LabA 38', D + 'execute as LabA run data get entity @s Health'); a.wait(0.4)
    f = max((lab.LAB / 'LabA/kata_trace').glob('anom*'), key=lambda x: x.stat().st_mtime).open(errors='ignore'); f.seek(0, 2)
    end = time.perf_counter() + 24; flow = 0
    while time.perf_counter() < end:
        new = f.read().splitlines(); coming = False
        for l in new:
            if 'FLOW a=' in l and '(you)' in l: flow = int(l.split('FLOW a=')[1].split()[0])
            if 'INCOMING' in l: coming = True
        if coming:
            say('data get entity LabA Health')
            a.tap('right', s=0.05, then=0.3)  # (the counter)
        elif flow >= 8: a.down('left'); a.wait(0.55); a.up('left'); flow = 0; a.wait(0.5)
        else: a.tap('left', s=0.04, then=0.11)
    a.wait(0.8); clean()
def thrown(a):
    """Back to a wall, beaten into it: does the view come round to it?"""
    say(D + 'fill -50 64 3 -38 68 3 stone_bricks'); go(-44, 64, 1.6, 180, 5); a.wait(0.6); say('execute as LabA at LabA run kata crew sabi 3 3'); a.wait(13)
    clean(); say(D + 'fill -50 64 3 -38 68 3 air')
def hurled(a):
    """The other player's heavies send LabA into a wall behind: the view on LabA's screen."""
    b = OTHER[0]; say(D + 'fill -50 64 3 -38 68 3 stone_bricks', 'gamemode adventure LabB'); a.release(); b.enter()
    for n in range(3):
        say(D + 'tp LabA -44 64 2.1 180 5', D + 'tp LabB -44 64 0.2 0 5', 'effect give LabA minecraft:instant_health 1 10 true'); b.wait(0.9)
        b.down('left'); b.wait(0.95); b.up('left'); b.wait(3.4)
    say(D + 'fill -50 64 3 -38 68 3 air', 'gamemode spectator LabB', D + 'spectate @e[tag=cam,limit=1] LabB'); b.wait(0.4); b.release(); a.enter()
def budokan(a):
    """Round the Budokan, floating (on foot the mat opens its menu): lobby, over the mat, mat level, the stands, the way in."""
    say('gamemode spectator LabA')
    for x, y, z, yaw, pitch in ((-62, 67, 92, 180, 5), (-62, 74, 78, 180, 35), (-62, 66, 72, 180, 5), (-80, 74, 62, -90, 25), (-62, 66, 52, 0, 5), (-54, 66, 90, 120, 5)):
        go(x, y, z, yaw, pitch); a.wait(1.7)
    say('gamemode adventure LabA')
def bout(a, card=None, most=27):
    """On foot onto the Budokan's mat, a bow, a bot picked on the card, and a round fought (by mashing)."""
    def on(fx, fy):
        x, y, w, h = a.rect(); play.u.SetCursorPos(int(x + w * fx), int(y + h * fy)); a.wait(0.15); a.tap('left', then=0.35)
    log = lab.LAB / 'server' / 'out.log'; over = lambda: log.read_text(errors='ignore').count('Bout on budokan')
    camera(-6, 4.5, 6); go(-61.5, 66, 67, 180, 8); a.wait(2.0); a.tap('v'); a.wait(2.0)
    if card: a.wait(0.8); on(*card)
    on(0.558, 0.667); on(0.5, 0.915); a.wait(2.6); a.tap('v'); a.wait(3.2)
    t, had = time.time(), over()
    while time.time() - t < most and over() == had:
        a.down('w'); a.wait(0.12); a.up('w'); click(a, then=0.22)
    a.release(); return over() > had
def at(p, fx, fy, hold=None):
    """Click (or drag to hold) at a place on someone's screen."""
    x, y, w, h = p.rect(); play.u.SetCursorPos(int(x + w * fx), int(y + h * fy)); p.wait(0.2)
    if hold: p.down('left'); p.wait(0.1); [(play.u.SetCursorPos(int(x + w * (fx + (hold - fx) * k / 8)), int(y + h * fy)), p.wait(0.04)) for k in range(1, 9)]; p.up('left')
    else: p.tap('left')
    p.wait(0.4)
def mash(a, secs):
    t = time.time()
    while time.time() - t < secs: a.down('w'); a.wait(0.12); a.up('w'); click(a, then=0.22)
    a.release()
def onmat(a): say('gamemode adventure LabA', 'kata dummies clear'); go(-61.5, 66, 66, 180, 8); a.wait(1.8); a.tap('v'); a.wait(2.4)
def survive(a):
    """Survival on the Budokan's mat, both of them in it: only LabA fights."""
    b = OTHER[0]; camera(-6, 5, 6); onmat(a); at(a, .795, .447); MARKS.append(('card', time.time())); at(a, .5, .839)
    say('gamemode adventure LabB', D + 'tp LabB -46 66 52 180 5'); a.wait(9); MARKS.append(('gathered', time.time())); a.wait(3.5); MARKS.append(('fight', time.time())); mash(a, 40)
    MARKS.append(('left', time.time())); a.wait(0.5); say('execute as LabA run tapout', 'execute as LabB run tapout'); a.wait(7); say('gamemode spectator LabB', D + 'spectate @e[tag=cam,limit=1] LabB'); go(-62, 66, 90); a.wait(2)
def teams(a):
    """A custom game: best of three, LabB steps on, slides over to LabA's side; two bots against them."""
    b = OTHER[0]; onmat(a); at(a, .598, .447); at(a, .5, .619); MARKS.append(('card', time.time())); a.wait(0.8); at(a, .5, .839); a.wait(0.8)
    say('gamemode adventure LabB', D + 'tp LabB -46 66 52 180 5'); a.wait(1.5); b.enter(); b.wait(0.6); MARKS.append(('lobby', time.time())); at(b, .56, .505, .44); b.wait(1.2); a.enter(); a.wait(0.4); at(a, .44, .505); at(a, .5, .614)
    a.wait(2); MARKS.append(('ready', time.time())); a.tap(LOCK); a.wait(3.4); MARKS.append(('fight', time.time())); a.wait(0.8)
    # (at LabB, their own side, close: the lock key, and nothing to take)
    a.tap(LOCK); say('execute at LabB run tp LabA ~ ~ ~2 180 5'); a.wait(0.3); MARKS.append(('mate', time.time())); a.tap(LOCK); a.wait(1); a.tap(LOCK); mash(a, 18); MARKS.append(('end', time.time())); a.wait(1); say('execute as LabA run tapout', 'execute as LabB run tapout'); a.wait(2.2); MARKS.append(('over', time.time())); a.wait(4.8); a.tap(LOCK); a.wait(1)
    say('gamemode spectator LabB', D + 'spectate @e[tag=cam,limit=1] LabB'); go(-62, 66, 90); a.wait(2)
LOCK = 'r'
def ungiven(a):
    """What an op gives and takes: V held with nothing given, given (out), taken while it's out, V tapped (a bow)."""
    def hold(n): MARKS.append((n, time.time())); a.down('v'); a.wait(1.3); a.up('v'); a.wait(1.2)
    say('kata aura take LabA all'); a.wait(0.6); hold('none'); say('kata aura give LabA storm'); a.wait(0.5); hold('given'); say('kata aura take LabA storm'); MARKS.append(('taken', time.time())); a.wait(1.5)
    MARKS.append(('bow', time.time())); a.tap('v'); a.wait(2); say('kata aura give LabA all'); a.wait(0.5)
def again(a):
    """Ippon Shobu, and another straight after it by bowing."""
    if bout(a, (0.4, 0.27), 26): a.wait(5.5); a.tap('v'); a.wait(4.5)
MARKS = []
def fresh(a):
    """A new dummy in front (one that's been hit fights back), out of its smoke."""
    a.release(); say('kata dummies clear'); go(-43.4, 64, 0.5, -90, 6); a.wait(0.15); say('execute as LabA at LabA run kata dummy'); a.wait(2.5)
def held(a): a.down('left'); a.wait(1.05); a.up('left'); a.wait(1.1)
def grab(a, others=0):
    """A dummy caught, worn down and dragged by the head, `others` more standing round where it'll come down."""
    a.release(); say('kata dummies clear'); go(-49, 64, 0.5, 90, 6); a.wait(4.8 if MARKS else 0.3); say('execute as LabA at LabA run kata dummy'); a.wait(1.2)
    say(D + 'execute at @e[name="Training dummy",limit=1] run tp LabA ~1.3 64 ~ 90 6'); a.wait(0.35)
    a.down('right'); a.wait(0.12); a.tap('left', s=0.04, then=0.35); a.up('right'); a.wait(0.25)
    for _ in range(3): a.tap('left', then=0.55)
    a.tap('g', then=0.3); go(-49, 64, 0.5, 90, 6); a.wait(0.5)
    say(*[D + f'summon kata_core:dummy {x} 64 {z}' for x, z in ((-50.6, 1.7), (-50.8, -0.9), (-51.8, 0.6))[:others]] if others < 3 else [D + f'summon kata_core:dummy {x} 64 {z} {{NoAI:1b}}' for x, z in ((-53.4, -1.0), (-54.6, -1.9), (-55.0, -0.6))]); a.wait(0.9 if others else 0.3)
def toss(a, wind=0.8): a.down('right'); a.wait(0.35); a.down('left'); a.wait(wind); a.up('left'); a.wait(0.1); a.up('right')
def slams(a):
    """Two slams running, with two stood where they land; one slam and then a full throw into a wall; a throw down the open street; a throw into two others."""
    want = (os.environ.get('SLAMS') or 'two wall open crowd').split(); camera(-3.0, 1.5, -2.8)
    if 'two' in want: grab(a, 2); MARKS.append(('two', time.time())); a.tap('left', then=1.15); a.tap('left', then=4.6)
    if 'wall' in want: say(D + 'fill -58 64 -3 -58 69 4 stone_bricks'); grab(a); MARKS.append(('wall', time.time())); a.tap('left', then=1.1); toss(a); a.wait(4.6); say(D + 'fill -58 64 -3 -58 69 4 air')
    if 'open' in want: grab(a); MARKS.append(('open', time.time())); camera(-1.2, 1.5, -3.2); say('tag @e[name="Training dummy"] add star'); toss(a); a.wait(5); camera(-3.0, 1.5, -2.8)
    if 'crowd' in want: grab(a, 3); MARKS.append(('crowd', time.time())); toss(a, 0.5); a.wait(4.5)
    if 'ups' in want: # thrown down the open street a few times, the camera by whoever was thrown, to see them get up
        camera(-1.0, 1.0, -2.4)
        for n in range(4): grab(a); MARKS.append((f'ups{n}', time.time())); say('tag @e[name="Training dummy"] add star'); toss(a, 0.25); a.wait(3.4)
    say('kata dummies clear'); camera()
def chase(a):
    """Flat out down the open street with two of a crew behind: do they keep up? (chase.py measures it.)"""
    camera(-5, 3.2, 2.5); go(-49, 64, 0.5, 90, 4); a.wait(0.8); say('execute as LabA at LabA run kata crew sabi 2 2'); a.wait(1.5); go(-55, 64, 0.5, 90, 4); a.wait(0.4)
    MARKS.append(('run', time.time())); a.down('shift', 'w'); a.wait(7); a.release(); a.wait(1.5); clean(); camera(); go(*STREET)
def floored(a):
    """Knocked down again and again with three of a crew round LabA, who does nothing about it: what lands while down?"""
    camera(-2.6, 1.8, 2.6); go(*STREET); a.wait(0.8); say('execute as LabA at LabA run kata crew sabi 3 2'); a.wait(2.5)
    for n in range(4):
        say('effect give LabA minecraft:instant_health 1 10 true'); a.wait(6)
    clean(); camera()
def pummel(a):
    """Slammed twice and gone down onto, once for each of the pummels, from beside them."""
    camera(-1.9, 1.3, -2.0)
    for k in (os.environ.get('PUMMELS') or 'hammers rain collar one_two').split():
        say('kata pummel ' + k); grab(a, 2); MARKS.append((k, time.time())); a.tap('left', then=1.15); a.tap('left', then=1.0)
        for _ in range(3): a.tap('left', then=0.28)
        a.wait(3.2)
    say('kata pummel any', 'kata dummies clear'); camera()
def rollout(a):
    """Put down with someone on top: taken once, rolled out of with a way pressed, rolled out of with none, and rolled out of a plain knockdown."""
    camera(1.6, 1.5, 2.8)
    for k in ('side', 'plain', 'side2'):
        a.release(); say('kata dummies clear', 'effect give LabA minecraft:instant_health 1 10 true'); go(-49, 64, 0.5, 90, 10); a.wait(0.9)
        say(D + 'summon kata_core:dummy -50.4 64 0.9')
        a.wait(1.4); MARKS.append((k, time.time())); say('execute as LabA at LabA run kata pummel me')
        a.wait({'side': 1.5, 'plain': 1.2, 'side2': 1.0}[k])
        (a.down('d' if k == 'side' else 'a') if k != 'plain' else None); a.tap('space', then=0.25); a.up('d', 'a'); a.wait(1.6)
    say('kata dummies clear'); camera()
def runpunch(a):
    """A click off a full sprint: into one stood there, at nobody, and into one in a guard, seen from the side."""
    camera(-1.5, 1.2, -3.2)
    for k in (os.environ.get('RUNS') or 'hit hold hold2 holdair holdair2').split():
        a.release(); say('kata dummies clear'); go(-48, 64, 0.5, 90, 4); a.wait(0.3)
        if 'air' not in k: say(D + 'summon kata_core:dummy ' + ('-62.5' if k[:4] == 'hold' else '-58.5') + ' 64 0.5')
        a.wait(1.6); MARKS.append((k, time.time())); a.down('shift', 'w'); a.wait(0.62 if k == 'hit' else 0.7); a.tap('left', s=1.0 if k[:4] == 'hold' else 0.05, then=0.5); a.wait(0.5); a.release(); a.wait(1.8)
    say('kata dummies clear'); camera()
def slip(a):
    """Caught off balance: a light and a heavy into a dummy that's stumbling, from two sides, then LabA caught the same way."""
    camera(-2.4, 1.4, -3.0)
    for k in (os.environ.get('SLIPS') or 'light side me me2').split():
        a.release(); say('kata dummies clear', 'effect give LabA minecraft:instant_health 1 10 true'); go(-49, 64, 0.5, 90, 4); a.wait(0.4)
        if k[0] == 'm': say('execute as LabA at LabA run kata crew sabi 1 2'); a.wait(1.2)
        else: say(D + 'summon kata_core:dummy -50.9 64 ' + ('0.5' if k == 'light' else '1.2')); a.wait(1.6)
        MARKS.append((k, time.time())); say('execute as LabA at LabA run kata stumble')
        if k[0] == 'm': a.wait(6)
        else: a.tap('left', then=2.4)
    say('kata dummies clear'); clean(); camera()
def hands(a):
    """Four stood about, one of them faced: LabA walks up at ease, guards at one, lets it down again."""
    camera(-4.6, 2.2, 0.1); a.release(); go(-46, 64, 0.5, 90, 4); a.wait(0.5)
    for x, z, y in ((-50.5, 0.5, -90), (-49.5, 3, -120), (-49.5, -2, -60), (-44, 2.4, -90)): say(D + f"summon kata_core:dummy {x} 64 {z} {{Rotation:[{y}f,0f]}}")
    a.wait(1.5); MARKS.append(('ease', time.time())); a.down('w'); a.wait(0.35); a.up('w'); a.wait(1.2)
    MARKS.append(('guard', time.time())); a.down('right'); a.wait(2.2); a.up('right'); MARKS.append(('off', time.time())); a.wait(5); say('kata dummies clear'); camera()
def runs(a):
    """Both runs: straight, weaving with the mouse, weaving with the keys; from beside and from behind."""
    import json
    for look in (os.environ.get('RUNLOOKS') or 'swept back,scrappy').split(','):
        (lab.LAB / 'LabA/config/kizuna/kata_look.json').write_text(json.dumps({'run': look})); (lab.LAB / 'LabA/kata_trace/command').write_text('deck')
        for k, cam in (('side', (0, 1.0, -4.2)), ('back', (-4.2, 1.5, 0))):
            camera(*cam); a.release(); go(-40, 64, 0.5, 90, 4); a.wait(1.0); MARKS.append((look.split()[-1] + '-' + k, time.time()))
            a.down('shift', 'w'); a.wait(1.3)
            for d in (32, -64, 64, -32): a.turn(d, s=0.35)
            for q in ('d', 'a', 'd'): a.down(q); a.wait(0.4); a.up(q)
            a.wait(0.3); a.release(); a.wait(0.8)
    camera(); go(*STREET)
def lines(a):
    """The same string, then a held heavy, in every outline look, on the player's own screen."""
    for k in (os.environ.get('LOOKS') or 'glow ink flash smear').split():
        a.type('/kfx line ' + k); fresh(a); MARKS.append((k, time.time()))
        for _ in range(3): click(a, then=0.34)
        a.wait(0.4); fresh(a); MARKS.append((k + '+', time.time())); held(a)
    a.type('/kfx line flash')
def frames(a):
    """A held heavy in every impact-frame look."""
    import subprocess, sys
    if os.environ.get('ART'):
        subprocess.run([sys.executable, 'deck.py', 'style', os.environ['ART']], check=True, stdout=subprocess.DEVNULL); (lab.LAB / 'LabA/kata_trace/command').write_text('deck'); a.wait(2)
    for k in (os.environ.get('FRAMES') or 'none ink negative lines duo manga star void').split():
        k, _, way = k.partition(':'); a.type('/kfx frames ' + k); fresh(a); say('execute as @e[type=kata_core:dummy,name="Training dummy"] run data merge entity @s {Skill:0}'); a.wait(0.2); MARKS.append((k, time.time())); w = list(way); [a.down(x) for x in w]; held(a); a.release()
    a.type('/kfx frames ' + os.environ.get('KEEP', 'negative'))
def aura(a):
    """Every aura let out on the player's own screen and the watcher's: stood, a run, two strikes, a held heavy, then put away."""
    camera(-1.4, 0.9, 3.4)
    for n, k in enumerate((os.environ.get('AURAS') or 'blaze:gold shroud:azure night:crimson cinder:ember storm:violet').split()):
        look, tint = k.split(':'); a.type('/aura ' + look); a.type('/aura ' + tint); a.release(); say('kata dummies clear'); go(-43.4, 64, 0.5, -90, 6); a.wait(4 if n == 0 else 1.2); MARKS.append((k, time.time()))
        a.tap('v', s=0.4, then=0.9); a.turn(180, 0, 2.0); a.turn(180, 0, 2.0); a.tap('space', then=0.9); a.tap('space', then=0.9); MARKS.append(('run', time.time())); a.down('shift', 'w'); a.wait(2.4); a.release(); a.wait(0.8); go(-43.4, 64, 0.5, -90, 6); a.wait(0.5); fresh(a); a.wait(0.5); MARKS.append(('hits', time.time()))
        for _ in range(4): click(a, then=0.42)
        held(a); a.tap('v', s=0.4, then=0.6)
    camera()
def focus(a):
    """Focus: things lying about, a chest, one stood in front and two behind a wall; then on the roofs, a keepsake found with it and taken; then the street."""
    go(-43.4, 64, 0.5, -90, 8); say('kata dummies clear', D + 'fill -36 64 -4 -36 67 1 minecraft:stone_bricks', D + 'setblock -39 64 4 minecraft:chest')
    for x, z, i in ((-40, -2, 'diamond_sword'), (-39.5, 1.6, 'bread'), (-41, 3, 'golden_apple')): say(D + f'summon item {x} 64.2 {z} {{Item:{{id:"minecraft:{i}",count:1}}}}')
    say(D + 'summon kata_core:dummy -38.5 64 -0.6', D + 'summon kata_core:dummy -33.5 64 -1.5', D + 'summon kata_core:dummy -33 64 0.4'); camera(-1.6, 0.9, 3.4); a.wait(1.5)
    say(D + 'summon cow -41 64 -6', D + 'summon sheep -41 64 -7', D + 'summon pig -41 64 -8 {CustomName:\'"Farm pig"\'}'); a.wait(0.5); say(D + 'execute if entity @e[type=cow]', D + 'execute if entity @e[type=sheep]', D + 'execute if entity @e[type=pig]', D + 'kill @e[type=pig]')
    MARKS.append(('range', time.time())); a.tap('side', then=2.4); a.turn(50, 0, 1.0); a.turn(-100, 0, 1.6); a.wait(2.6)
    MARKS.append(('held', time.time())); a.down('side'); a.wait(2.2); a.tap('v', s=0.4, then=0); a.wait(2); a.up('side'); a.wait(2.5); a.tap('v', s=0.4, then=0); a.wait(4)
    say(D + 'fill -36 64 -4 -36 67 1 minecraft:air', D + 'setblock -39 64 4 minecraft:air', 'kata dummies clear', D + 'kill @e[type=item]', D + 'kill @e[type=kata_core:dummy,x=-39,y=60,z=-5,dx=8,dy=10,dz=10]')
    go(cx(22.5), 84, cz(14.3), -83, 10); a.wait(3.5); MARKS.append(('roof', time.time())); a.tap('side', then=1.8); a.down('w'); a.wait(1.75); a.release(); a.wait(3.5)
    go(-55.5, 64, -56, 180, 2); a.wait(4); MARKS.append(('street', time.time())); a.tap('side', then=2.2); a.turn(80, 0, 1.6); a.wait(2.5); camera()
def opening(a):
    """Every aura let out and put away again in Focus, on the pavement by a lamp."""
    go(-43.4, 64, 0.5, -60, 6); a.wait(3); camera(1.5, 0.3, 3.0); a.wait(0.5)
    for k in (os.environ.get('AURAS') or 'blaze:gold shroud:azure night:crimson cinder:ember storm:violet').split():
        n, c = k.split(':'); a.type('/aura ' + n); a.type('/aura ' + c); a.wait(0.3); MARKS.append(('open ' + n, time.time()))
        a.down('side'); a.wait(1.3); a.tap('v', s=0.4, then=0); a.wait(2.4); a.tap('v', s=0.4, then=0); a.wait(1.6); a.up('side'); a.wait(1.2)
    camera()
def reach(a):
    """Every aura with someone stood near: held out in a burst over them, then only worn."""
    if os.environ.get("WASON"): a.tap("v", s=0.4, then=0.6)  # (one was left out by the last run)
    go(-43.4, 64, 0.5, -90, 6); say('kata dummies clear', D + 'summon kata_core:dummy -41.2 64 0.1', D + 'summon kata_core:dummy -42.0 64 2.2'); a.wait(2); camera(-1.7, 2.6, 4.0); a.wait(0.5)
    for k in (os.environ.get('AURAS') or 'blaze:gold shroud:azure night:crimson cinder:ember storm:violet').split():
        n, c = k.split(':'); a.type('/aura ' + n); a.type('/aura ' + c); a.wait(0.3); MARKS.append(('reach ' + n, time.time()))
        a.down('v'); a.wait(1.0); a.down('shift'); a.wait(2.0); a.up('shift'); a.up('v'); a.wait(4.2); a.tap('v', s=0.4, then=0.5)
    say('kata dummies clear'); camera()
def push(a):
    """Every aura let out with the key held on: it pours out, settles, and rests when it's let go."""
    go(-43.4, 64, 0.5, -90, 6); a.wait(3); camera(-1.4, 1.2, 4.2); a.wait(0.5)
    for k in (os.environ.get('AURAS') or 'blaze:gold shroud:azure night:crimson cinder:ember storm:violet').split():
        n, c = k.split(':'); a.type('/aura ' + n); a.type('/aura ' + c); a.wait(0.3); MARKS.append(('push ' + n, time.time()))
        a.down('v'); a.wait(4.2); a.up('v'); a.wait(1.4); a.tap('v', s=0.4, then=0.9)
    camera()
def wild(a):
    """Every aura held on past its way out: wilder, then calm by itself; then the run key with it: it boils up and ruptures."""
    go(-43.4, 64, 0.5, -90, 6); a.wait(3); camera(-1.4, 1.2, 4.2); a.wait(0.5)
    for k in (os.environ.get('AURAS') or 'blaze:gold shroud:azure night:crimson cinder:ember storm:violet').split():
        n, c = k.split(':'); a.type('/aura ' + n); a.type('/aura ' + c); a.wait(0.3); MARKS.append(('wild ' + n, time.time()))
        a.down('v'); a.wait(4.6); MARKS.append(('rupture ' + n, time.time())); a.down('shift'); a.wait(2.4); a.up('shift'); a.up('v'); a.wait(1.2); a.tap('v', s=0.4, then=0.9)
    camera()
def flood(a):
    """LabB in Focus, near and then far, while LabA bursts: what it does to the sight of somebody open to it."""
    b = OTHER[0]; go(-43.4, 64, 0.5, 90, 0); say('gamemode adventure LabB')
    for n, k in enumerate((os.environ.get('AURAS') or 'blaze:gold shroud:azure').split()):
        look, c = k.split(':'); a.enter(); a.type('/aura ' + look); a.type('/aura ' + c)
        for far in (5, 18):
            say(D + f'tp LabB {-43.4 - far} 64 0.5 -90 0'); a.wait(0.6); a.tap('v', s=0.4, then=0.8); b.enter(); b.tap('side', then=0.5); a.enter(); MARKS.append((f'flood {look} {far}', time.time()))
            a.down('v', 'shift'); a.wait(3.0); a.up('v'); a.up('shift'); a.wait(1.6); a.tap('v', s=0.4, then=0.8); a.wait(1.5)
    say('gamemode spectator LabB', D + 'spectate @e[tag=cam,limit=1] LabB')
def kinetic(a):
    """Every aura in a fight: let out, a string, the same again (it's built up by then), a held heavy, then left alone, and put away."""
    camera(-1.6, 1.0, 3.2)
    for k in (os.environ.get('AURAS') or 'blaze:gold dragon:jade').split():
        look, tint = k.split(':'); a.type('/aura ' + look); a.type('/aura ' + tint); fresh(a); a.tap('v', s=0.4, then=1.4); a.tap('r', then=0.3); MARKS.append((k, time.time()))
        for _ in range(9): click(a, then=0.36)
        held(a); a.wait(0.8); a.tap('r', then=0.1); a.tap('v', s=0.4, then=1.0)
    say('kata dummies clear'); camera()
def cracks(a):
    """Cinder over the pavement: walked, run, jumped, a burst walked about in."""
    go(-46, 64, 0.5, 90, 14); camera(1.6, 2.6, 4.0); a.type('/aura cinder'); a.type('/aura ember'); a.wait(1); a.tap('v', s=0.4, then=1.2)
    MARKS.append(('walk', time.time())); a.down('w'); a.wait(2.2); a.up('w'); a.wait(0.8); MARKS.append(('run', time.time())); a.down('shift', 'w'); a.wait(1.7); a.release(); a.wait(1.0)
    a.turn(180, 0, 0.4); MARKS.append(('jump', time.time())); a.tap('space', then=1.6); MARKS.append(('burst', time.time())); a.down('v', 'shift'); a.wait(1.4); a.down('w'); a.wait(1.6); a.release(); a.wait(2.0); a.tap('v', s=0.4, then=0.6); camera()
def faroff(a):
    """LabB in Focus, walking across, while LabA bursts: near, then a long way down the street. Is the light on them, and does it stay there?"""
    b = OTHER[0]; go(-43.4, 64, 0.5, 90, 0); say('gamemode adventure LabB'); look, c = (os.environ.get('AURAS') or 'blaze:gold').split()[0].split(':'); a.enter(); a.type('/aura ' + look); a.type('/aura ' + c)
    for far in map(int, (os.environ.get('FAR') or '9 45 75').split()):
        say(D + f'tp LabB {-43.4 - far} 64 0.5 -90 0'); a.enter(); a.wait(1.5); a.tap('v', s=0.4, then=0.9); a.down('v', 'shift'); a.wait(0.9)
        b.front(); [b._key(k, True) for k in ('v',)]; b.tap('side', then=1.0); MARKS.append((f'far{far}', time.time())); b.down('w'); b.wait(1.4); b.up('w'); b.down('s'); b.wait(1.2); b.release()
        for k in ('v', 'shift'): a._key(k, False)
        a.held.clear(); b._key('v', False); b.wait(3.0); a.enter(); a.tap('v', s=0.4, then=1.0); a.wait(1.0)
    say('gamemode spectator LabB', D + 'spectate @e[tag=cam,limit=1] LabB')
def rolls(a):
    """Locked on to one, put on the floor, and up out of it by a roll each way: does all of them go over?"""
    camera(1.8, 1.0, 2.6)
    for k in ('w', 'a', 's', 'd', 'wa', 'sd'):
        a.release(); say('kata dummies clear', 'effect give LabA minecraft:instant_health 1 10 true'); go(-49, 64, 0.5, 90, 6); a.wait(0.5); say(D + 'summon kata_core:dummy -51.6 64 0.5 {NoAI:1b,Rotation:[-90f,0f]}'); a.wait(1.0); a.tap('r', then=0.5)
        say('execute as LabA at LabA run kata pummel me'); a.wait(1.1); MARKS.append(('roll ' + k, time.time())); a.down(*k); a.tap('space', then=0.4); a.up(*k); a.wait(1.2)
    say('kata dummies clear'); camera()
def players(a):
    """One player caught, held and thrown by the other, who presses space the whole while: how far do they go, and are they limp on both screens?"""
    b = OTHER[0]; say('kata dummies clear', 'gamemode adventure LabB', 'effect give LabB minecraft:resistance 600 4 true')
    for n in range(int(os.environ.get('TIMES') or 2)):
        say('effect give LabB minecraft:instant_health 1 10 true', D + 'tp LabA -49 64 0.5 90 6', D + 'tp LabB -50.3 64 0.5 -90 0'); a.enter(); a.wait(1.2)
        a.down('right'); a.wait(0.12); a.tap('left', s=0.04, then=0.35); a.up('right'); a.wait(0.25)
        for _ in range(3): a.tap('left', then=0.55)
        a.tap('g', then=0.5); MARKS.append((f'held{n}', time.time())); say('data get entity LabB Pos')
        b.front(); [b.tap('space', then=0.12) for _ in range(5)]; a.front(); a.wait(0.2)
        go(-49, 64, 0.5, 90, 6); a.wait(0.7); say('say FROM', 'data get entity LabB Pos'); MARKS.append((f'throw{n}', time.time())); toss(a); a.wait(3.2); say('say TO', 'data get entity LabB Pos'); a.wait(0.4)
    say('gamemode spectator LabB', D + 'spectate @e[tag=cam,limit=1] LabB')
def npcthrow(a):
    """The same throw as players', of a dummy: how far does it go?"""
    d = D + 'data get entity @e[name="Training dummy",limit=1] Pos'
    for n in range(int(os.environ.get('TIMES') or 2)):
        grab(a); say('say FROM', d); MARKS.append((f'npc{n}', time.time())); toss(a); a.wait(3.2); say('say TO', d); a.wait(0.4)
    say('kata dummies clear')
def eggs(a):
    """A crew leader and two of theirs stood about, looked at plainly, then in Focus; then set on LabA."""
    go(-43.4, 64, 0.5, -90, 4); say('kata dummies clear'); a.wait(0.5); say('execute as LabA at LabA run kata crew sabi 3 2'); a.wait(0.4); MARKS.append(('leader', time.time())); a.down('s'); a.wait(1); a.up('s'); MARKS.append(('eggs', time.time())); a.down('side'); a.wait(4); a.up('side'); a.wait(2); clean()
def seats(a):
    """Four stood there, seen from the front, the side, the back and a corner, one of them big, in Focus: is each one's soul inside them?"""
    go(-43.5, 64, 0.5, -90, 4); camera(); say('kata dummies clear'); a.wait(0.5)
    for i, (yaw, skill, big) in enumerate(((90, 3, 1), (0, 1, 1), (-90, 2, 1.25), (45, 0, 1))): say(D + f'summon kata_core:dummy {-39.8 + 0.3 * abs(i - 1.5)} 64 {-1.6 + 1.4 * i} {{Skill:{skill},Rotation:[{yaw}f,0f],attributes:[{{id:"minecraft:generic.scale",base:{big}}}]}}')
    a.wait(0.6); MARKS.append(('seats', time.time())); a.tap('side', then=0.3); a.wait(7.6); say('kata dummies clear')
def soulfall(a):
    """In Focus: LabA sent flying by the other one's heavy, down and up again, twice; then a dummy put on its back. Is each soul still in its chest?"""
    b = OTHER[0]; say('kata dummies clear', 'gamemode adventure LabB'); camera(-1.6, 1.0, 3)
    for n in range(2):
        say(D + 'tp LabA -44 64 0.9 180 5', D + 'tp LabB -44 64 -1.0 0 5', 'effect give LabA minecraft:instant_health 1 10 true'); a.wait(0.8); a.tap('side', then=0.2); a.release()
        b.enter(); b.down('left'); b.wait(0.95); b.up('left'); MARKS.append((f'sent {n}', time.time())); b.wait(3.6); b.release(); a.enter(); a.wait(1.2)
    say('gamemode spectator LabB', D + 'spectate @e[tag=cam,limit=1] LabB'); go(-49, 64, 0.5, 90, 4); say(D + 'summon kata_core:dummy -50.9 64 0.5'); a.wait(1.2); a.tap('side', then=0.2); say('execute as LabA at LabA run kata stumble')
    MARKS.append(('floored', time.time())); a.tap('left', then=4); camera(); clean()
def duel(a):
    """Two bots on the Budokan's mat, a master and a beginner: whose fight is it? Then an even pair."""
    x, y = (os.environ.get('LEVELS') or '3 1').split(); say('gamemode spectator LabA'); go(-50, 70, 57, 180, 28); a.wait(1.5)
    MARKS.append((f'duel {x} {y}', time.time())); say(f'kata bout bots budokan {x} {y} knockout 1 1'); a.wait(int(os.environ.get('SECS') or 40)); say('gamemode adventure LabA')
def ranks(a):
    """Three, then six, then nine of a crew on LabA, who only stands there and then moves off: how do they stand?"""
    camera(-4.5, 5.5, 5); say("effect give LabA minecraft:resistance 60 3 true")
    for n in map(int, (os.environ.get("RANKS") or "2 4 7 10").split()):
        go(*STREET); a.wait(1); MARKS.append((f'ranks {n}', time.time())); say(f'execute as LabA at LabA run kata crew tetsu {n} 2'); a.wait(9); clean()
    camera(); say('effect clear LabA minecraft:resistance')
def guards(a):
    """LabA's guard put up into their blows, and a blow back; then swinging into theirs."""
    fresh(a); camera(-1.8, 0.9, 3.4); say('execute as @e[type=kata_core:dummy,name="Training dummy"] run data merge entity @s {Skill:3}'); click(a); a.wait(0.5); MARKS.append(('guards', time.time()))
    for _ in range(14): a.down('right'); a.wait(0.5); a.up('right'); a.wait(0.15); click(a); a.wait(0.25)
    MARKS.append(('trade', time.time()))
    for _ in range(40): click(a, then=0.28)
    camera()
def space(a):
    """The town for its room: from high up, then down each kind of street at eye height, on the pavement and over the road (GRID: pitch and street width, as Town has them)."""
    p, r = map(int, (os.environ.get('GRID') or '124 25').split()); lo = -((4 * p + r) // 2); X = lambda i, d=0: lo + r + i * p + d; m = r // 2
    say('gamemode spectator LabA')
    for name, x, y, z, yaw, pitch in (
        ('above', 0, 235, 175, 180, 52), ('north', X(1, 43), 130, X(0, 150), 180, 48), ('homes', X(0, 43), 112, X(3, 40), 180, 62), ('shops', X(2, 43), 112, X(2, 118), 180, 50),
        ('crossing', X(1) - m, 74, X(1, -m) + 22, 180, 20), ('pavement', X(2, 5), 65.7, X(1) - 3, 90, 2), ('home street', X(0, 87) + 3, 65.7, X(2, 70), 180, 0), ('home road', X(0, 87) + m, 65.5, X(2, 80), 180, 0),
        ('downtown', X(0, 30), 65.7, X(0, 87) + 3, -140, -6), ('tower square', X(0, 28), 65.7, X(0, 45), -20, -8), ('shop street', X(2) - 3, 65.7, X(2, 75), 180, 0), ('old centre', X(2, 40), 65.7, X(0) - 3, 90, 0),
        ('alley', X(2, 4), 65.7, X(0, 20), -90, 0), ('school', X(1, 50), 65.7, X(1, 45), 180, -6)):
        go(x + .5, y, z + .5, yaw, pitch); a.wait(2.4 if y > 100 else 1.8); MARKS.append((name.replace(' ', '_'), time.time())); a.wait(.5)
    say('gamemode adventure LabA'); go(*STREET)
def stroll(a):
    """At a run down the pavement: past the school's gate, along the shops, up the old centre's front, and down the arcade."""
    say('execute as LabA run story skip'); a.wait(1.5); camera(2.6, 1.5, 3.2)
    for name, x, z, yaw in (('gate', -22, -10.2, 90), ('shops', 40, 10.2, -90), ('front', 111, cz(0) - 1.7, 90), ('arcade', 108, cz(42) + 1.5, 90), ('lane', cx(51) + 1.5, cz(2), 0)):
        go(x, 64.6, z, yaw, 3); a.wait(1.2); bring((x, 64.6, z)); a.enter(); a.wait(.3); MARKS.append((name, time.time())); a.down('w', 'shift'); a.wait(4.6); a.release(); a.wait(.5)
    camera(); go(*STREET)
def mashed(a):
    """The dodge key mashed with nothing coming (how many go?), then blow after blow into a good one: how often is LabA left open?"""
    say('kata dummies clear'); go(-43.4, 64, 0.5, -90, 6); a.wait(.8); f = max((lab.LAB / 'LabA/kata_trace').glob('anom*'), key=lambda x: x.stat().st_mtime).open(errors='ignore'); f.seek(0, 2); t = time.time(); MARKS.append(('mashed', t))
    while time.time() - t < 6: a.tap('alt', s=.04, then=.06)
    a.wait(.4); print('mashed for 6 s: dodges', sum('DODGE a=' in l and '(you)' in l for l in f.read().splitlines()), flush=True)
    say(D + 'summon kata_core:dummy -41.6 64 0.5 {Skill:3}', 'effect give LabA minecraft:resistance 40 2 true'); a.wait(3); camera(1.1, 0.5, 3.6)
    say(D + 'damage @e[type=kata_core:dummy,limit=1,sort=nearest,x=-41,y=64,z=0] 0.1 minecraft:mob_attack by LabA'); t = time.time(); MARKS.append(('into it', t)); n = 0
    while time.time() - t < 24:
        say(D + 'execute as LabA at @s run tp @s ~ ~ ~ facing entity @e[type=kata_core:dummy,limit=1,sort=nearest] eyes', D + 'execute as LabA at @s unless entity @e[type=kata_core:dummy,distance=..2.6] run tp @s ^ ^ ^0.8'); a.tap('left', s=.04, then=.5); n += 1
        if n % 4 == 0: a.wait(1.1)
    camera()
    l = f.read().splitlines(); you = [x for x in l if '(you)' in x]
    print('blows', n, 'landed', sum('HIT/' in x and '(you)' not in x for x in l), 'left open', sum('OPENED' in x for x in you), 'hit', sum('HIT/' in x for x in you), 'clashes', sum('CLASH' in x for x in l), flush=True); say('effect clear LabA')
def slipped(a):
    """One good dummy on LabA, who gets out of the way as each blow comes (back, aside, under) and answers it as soon as a person could: what comes of it?"""
    say('kata dummies clear', 'effect give LabA minecraft:instant_health 1 10 true'); go(-43.4, 64, 0.5, -90, 6); a.wait(.6); camera(1.1, 0.5, 3.6)
    say(D + 'summon kata_core:dummy -41.2 64 0.5 {Skill:%s}' % (os.environ.get('SKILL') or 2)); a.wait(1.2); a.tap('r', then=.2); say(D + 'damage @e[type=kata_core:dummy,limit=1,sort=nearest,x=-41,y=64,z=0] 0.1 minecraft:mob_attack by LabA')
    f = max((lab.LAB / 'LabA/kata_trace').glob('anom*'), key=lambda x: x.stat().st_mtime).open(errors='ignore'); f.seek(0, 2); log = []; ways_ = [('s',), ('a',), ('w',), ('d',)]; n = turn = 0
    eyes = D + 'execute as LabA at @s run tp @s ~ ~ ~ facing entity @e[type=kata_core:dummy,limit=1,sort=nearest] eyes'
    def read():
        new = [l.split('\t') for l in f.read().splitlines()]; new = [(int(l[1][:-2]) / 1000, l[4]) for l in new if len(l) > 4]; log.extend(new); return new
    end = time.perf_counter() + int(os.environ.get('SECS') or 45); MARKS.append(('slipped', time.time()))
    while time.perf_counter() < end:
        if not any('INCOMING' in w or 'lands in' in w for _, w in read()):
            if time.perf_counter() > turn: say(eyes); turn = time.perf_counter() + .4
            a.wait(.01); continue
        w = ways_[n % 4]; n += 1; a.down(*w); a.tap('alt', s=.04); a.up(*w); a.wait(.2)
        if any(w.startswith('EVADED') and '(you)' in w for _, w in read()):
            say(eyes); a.wait(float(os.environ.get('LATE') or .12)); a.tap('left', s=.04, then=.3); a.tap('left', s=.04, then=.25)
            if n % 3 == 0: say('effect give LabA minecraft:instant_health 1 10 true', D + 'effect give @e[type=kata_core:dummy] minecraft:instant_health 1 10 true')
    a.wait(.5); read(); got = dict(answered=0, clash=0, struck=0, nothing=0)
    slips = [t for t, w in log if w.startswith('EVADED') and '(you)' in w]
    for i, t in enumerate(slips):
        for u, w in log:
            if not t < u < min(t + 1.6, slips[i + 1] if i + 1 < len(slips) else 1e9): continue
            k = 'clash' if w.startswith('CLASH') else 'answered' if w.startswith('HIT') and '(you)' not in w else 'struck' if w.startswith('HIT') else None
            if k: got[k] += 1; break
        else: got['nothing'] += 1
    print('dodges', n, 'slipped', len(slips), got, 'hit in all', sum(w.startswith('HIT') and '(you)' in w for _, w in log), flush=True); camera()
def sense(a):
    """A burst in the school yard, by the ones who stand about there: they stop, look, and back away; and once let go of, there's no more of it."""
    go(-78.5, 64, -68.5, -60, 6); a.wait(4); camera(-2.5, 1.4, 6.5); a.wait(1.5); a.type('/aura void'); a.type('/aura violet'); a.wait(0.3); MARKS.append(('sense', time.time()))
    a.down('v'); a.wait(1.0); a.down('shift'); a.wait(3.5); a.up('shift'); a.up('v'); a.wait(2.5); camera()
def bow(a):
    """A bow, seen from the front."""
    go(-43.5, 64, 0.5, 180, 5); a.wait(1.0); a.tap('v'); a.wait(2.6)
KINDS = 'skyline headcrack last_word thousand_palms eye_of_the_storm whirlwind moonfall heavens_gate flash_kick'
def finish(a):
    """Every finisher (or LOOKS'), each on someone one blow from the end: up to them, one left click."""
    camera(-0.6, 0.6, 3.4)
    for k in (os.environ.get('LOOKS') or KINDS).split():
        a.release(); say('kata finisher ' + k, 'kata dummies clear', 'execute as @e[type=kata_core:dummy,name="Training dummy"] run data merge entity @s {Respawn:0b,Mortal:1b}', D + 'kill @e[type=kata_core:dummy,name="Training dummy"]', 'effect give LabA minecraft:instant_health 1 10 true'); go(-43.4, 64, -44, -90, 6); a.wait(0.2)
        say('execute as LabA at LabA run kata dummy'); a.wait(1.7); say('execute as @e[type=kata_core:dummy,name="Training dummy"] run data merge entity @s {Mortal:1b,Respawn:0b,Skill:0}', 'execute as @e[type=kata_core:dummy,name="Training dummy"] run damage @s 39'); a.wait(0.12)
        click(a, then=0.5); MARKS.append((k, time.time() - 0.5))
        for _ in range(3): click(a, then=0.45)
        a.wait(1.3)
    say('kata finisher any'); camera()
def launch(a):
    """Someone in reach, space and a click together: up they go, and you after them, whatever space does otherwise."""
    camera(-1, 0.8, 3.6); go(*STREET, 90); a.enter()
    for n in range(4):
        go(*STREET, 90); say(D + 'kill @e[type=kata_core:dummy,name="Training dummy"]', 'execute as LabA at LabA run kata dummy'); a.wait(1.5); session.launcher(a)
    say(D + 'kill @e[type=kata_core:dummy,name="Training dummy"]'); camera()
def spam(a):
    """Left click over and over on someone a few hits from the end: does the finisher come by itself, every time?"""
    camera(-0.6, 0.6, 3.4)
    for n in range(int(os.environ.get('SPAMS') or 5)):
        a.release(); say('kata dummies clear', 'execute as @e[type=kata_core:dummy,name="Training dummy"] run data merge entity @s {Respawn:0b,Mortal:1b}', D + 'kill @e[type=kata_core:dummy,name="Training dummy"]', 'effect give LabA minecraft:instant_health 1 10 true'); go(-43.4, 64, -44, -90, 6); a.wait(0.2)
        say('execute as LabA at LabA run kata dummy'); a.wait(1.6); say('execute as @e[type=kata_core:dummy,name="Training dummy"] run data merge entity @s {Mortal:1b,Respawn:0b,Skill:%d}' % (n % 3), 'execute as @e[type=kata_core:dummy,name="Training dummy"] run damage @s %d' % (31 + n % 3)); MARKS.append((f'spam{n}', time.time()))
        for _ in range(26): click(a, then=0.17)
        a.wait(0.8)
    camera()
OTHER = []
def air(a):
    """Jumping in at one of them, striking on the way: from near, from too far, and at nobody."""
    go(-50, 64, 0.5, -90); a.wait(0.6); say('execute as LabA at LabA run kata crew sabi 1 1'); a.wait(1.2)
    for n in range(6):
        a.down('w'); a.wait(0.12); a.tap('space', s=0.08, then=0.12); a.tap('left', s=0.04, then=0.25); a.tap('left', s=0.04, then=0.2); a.up('w'); a.wait(0.8)
    clean(); a.wait(0.5)
def where():
    """Where the player is now (their own game's trace, a fraction of a second old)."""
    f = max((lab.LAB / 'LabA/kata_trace').glob('trace*'), key=lambda x: x.stat().st_mtime)
    with f.open('rb') as h:
        h.seek(0, 2); h.seek(max(0, h.tell() - 60000)); rows = h.read().decode(errors='ignore').splitlines()[1:]
    for l in reversed(rows):
        if '"who":"me"' in l:
            try: return json.loads(l)['pos']
            except (ValueError, KeyError): pass
def went(since):
    """(seconds, x, y, z) of the player's own trace since then (its last moments)."""
    f = max((lab.LAB / 'LabA/kata_trace').glob('trace*'), key=lambda x: x.stat().st_mtime); out = []
    with f.open('rb') as h:
        h.seek(0, 2); h.seek(max(0, h.tell() - 6000000)); rows = h.read().decode(errors='ignore').splitlines()[1:]
    for l in rows:
        if '"who":"me"' in l:
            try: j = json.loads(l); out.append((j['ms'] / 1000, *j['pos']))
            except (ValueError, KeyError): pass
    return [o for o in out if o[0] > out[-1][0] - since]
def pace(a):
    """How fast the walk and the run go down a street, how long the run takes to get there, and a running jump on the flat and off a roof."""
    def speeds(name, secs, keys, jump=None, frm=(60, 64.5, -12, 90)):
        go(*frm); a.wait(1.2); a.down(*keys); a.wait(jump or secs)
        if jump: a.tap('space', s=0.06, then=0); a.wait(secs - jump)
        w = went(secs); a.release(); a.wait(0.5); v = []
        for i in range(len(w)):
            k = next((k for k in range(i, len(w)) if w[k][0] - w[i][0] >= 0.2), None)
            if k: v.append((w[i][0] - w[0][0], math.hypot(w[k][1] - w[i][1], w[k][3] - w[i][3]) / (w[k][0] - w[i][0])))
        top = max(s for _, s in v); by = next(t for t, s in v if s > top * 0.9); start = next(t for t, s in v if s > 0.5)
        ys = [q[2] for q in w]; up = [q for q in w if q[2] > ys[0] + 0.05] if jump else []
        print(f'{name}: top {top:.1f} m/s, 9/10 of it after {by - start:.2f} s' + (f', {max(ys) - ys[0]:.2f} up, {up[-1][0] - up[0][0]:.2f} s in the air, {math.hypot(up[-1][1] - up[0][1], up[-1][3] - up[0][3]):.1f} blocks' if up else ''), flush=True)
    speeds('walk', 3, ('w',)); speeds('run', 4, ('shift', 'w')); speeds('running jump', 3.4, ('shift', 'w'), 2.2)
def charge(a):
    """Space tapped, held a little, held right through: stood, at a run, and at a run off a roof's edge (held till it goes by itself, and pressed a moment late)."""
    def one(name, frm, keys, wait, hold, secs=2.2, yaw=None):
        go(*frm); a.wait(1.2)
        if keys: a.down(*keys)
        a.wait(wait); a.tap('space', s=hold, then=0); a.wait(secs - hold); w = went(secs + 0.2); a.release(); a.wait(0.5)
        y0, top = w[0][2], max(q[2] for q in w); up = [q for q in w if q[2] > y0 + 0.05]
        far = math.hypot(up[-1][1] - up[0][1], up[-1][3] - up[0][3]) if up else 0
        print(f'{name}: {top - y0:.2f} up, {(up[-1][0] - up[0][0]) if up else 0:.2f} s, {far:.1f} blocks, ends {w[-1][2] - y0:+.1f}', flush=True)
    st = (*STREET, 90); camera(0.3, 1.0, -4.2); bring(STREET); a.enter()
    one('stood, tap', st, (), .3, .07, 1.4); one('stood, half', st, (), .3, .38, 1.8); one('stood, full', st, (), .3, .85, 2.3)
    one('run, tap', st, ('shift', 'w'), 1.1, .07, 1.5); one('run, half', st, ('shift', 'w'), 1.1, .38, 1.9); one('run, full', st, ('shift', 'w'), 1.1, .75, 2.4); camera()
def edges(a):
    """A roof's edge, a gap and a lower roof past it: held right through (it goes by itself), let go before it, tapped a moment after it; then held into a wall."""
    fit(a); camera(-3, 1.4, -2); frm = (cx(78.5), 92, cz(14.5)); bring(frm); a.enter(); a.wait(.8); on = lambda p: p[0] < cx(67.5) and 87.5 < p[1] < 89.5
    leg(a, 'held through', frm, 90, [(lambda p: p[0] < cx(77.5), 'space', 1.6)], on)
    leg(a, 'let go before', frm, 90, [(lambda p: p[0] < cx(77.2), 'space', .3)], on)
    leg(a, 'tapped late', frm, 90, [(lambda p: p[1] < 91.97 and p[0] < cx(75), 'space', .05)], on)
    fit(a); a.enter(); a.wait(.4)
    leg(a, 'held into a wall', (cx(54.8) + 4, 88, cz(9.5)), 90, [(lambda p: p[0] < cx(54.8) + 3, 'space', 1.2)], lambda p: p[0] < cx(49.5) and p[1] > 91.5)
    go(cx(51.8) - .6, 88, cz(9.5), 90, 5); a.wait(1); a.tap('space', s=.8, then=0); a.down('w'); a.wait(1.6); a.release(); a.wait(.5); j = where(); print('up a wall from a stand', 'OK' if j[1] > 91.5 else 'MISSED', [round(v, 1) for v in j], flush=True); camera()
def past(a, there, most=4):
    end = time.time() + most
    while time.time() < end:
        j = where()
        if j and there(j): return True
        a.wait(0.02)
    return False
def fit(a):
    """Whole again (a break from an earlier fall): a fresh body."""
    say('gamerule doImmediateRespawn true', 'kill LabA'); a.wait(2.5); say('gamerule doImmediateRespawn false')
def swing(a):
    """Three chains hung in a row over a drop: a run, a jump at the first, let go of each on the way up, off onto the far roof."""
    fit(a); say(D + 'forceload add -48 -72 -32 -20'); go(-41.5, 100, -10); a.wait(0.5); say(*[D + c for c in ('fill -48 100 -72 -36 124 -20 air', 'fill -45 109 -30 -39 109 -20 white_concrete', 'fill -45 106 -71 -39 106 -60 white_concrete', 'fill -42 122 -62 -42 122 -30 iron_block', 'fill -42 111 -34 -42 121 -34 chain', 'fill -42 111 -43 -42 121 -43 chain', 'fill -42 111 -52 -42 121 -52 chain')])
    camera(8, 1.0, -1); go(-41.5, 110, -22.5, 180, 4); a.wait(2.6)
    a.down('shift', 'w'); past(a, lambda p: p[2] < -29.0); a.tap('space', s=0.08, then=0)
    for z in (-34, -43, -52): past(a, lambda p: p[2] < z - 3.2 and p[1] > 107, 3); a.tap('space', s=0.08, then=0.1)
    a.wait(1.4); a.release(); a.wait(0.6)
    go(-41.5, 111.2, -33.6, 180, 4); a.wait(0.3); a.down('w'); a.wait(5); a.release(); a.wait(1); camera(); go(*STREET); say(D + 'fill -48 100 -72 -36 124 -20 air', D + 'forceload remove -48 -72 -32 -20')
def spans(a):
    """Chains strung across a drop, one after another: a run, a jump at the first, let go of each going up, off onto the far roof. Then hung on one: still, pumped, along it."""
    fit(a); say(D + 'forceload add -52 -72 -32 -20'); go(-41.5, 100, -10); a.wait(0.5); say(*[D + c for c in ('fill -50 100 -72 -34 124 -20 air', 'fill -45 109 -30 -39 109 -20 white_concrete', 'fill -45 106 -71 -39 106 -60 white_concrete', 'fill -49 113 -56 -49 113 -32 iron_block', 'fill -35 113 -56 -35 113 -32 iron_block',
        *(f'fill -48 113 {z} -36 113 {z} chain[axis=x]' for z in (-34, -43, -52)))])
    camera(8, 1.0, -1); go(-41.5, 110, -22.5, 180, 4); a.wait(2.6)
    a.down('shift', 'w'); past(a, lambda p: p[2] < -29.0); a.tap('space', s=0.08, then=0)
    for z in (-34, -43, -52): past(a, lambda p: p[2] < z - float(os.environ.get('OUT', 1.4)) and p[1] > 110.6, 3); a.tap('space', s=0.08, then=0.1)
    a.wait(1.4); a.release(); a.wait(0.6)
    go(-41.5, 111.4, -33.5, 180, 4); a.wait(1.2); a.down('w'); a.wait(3); a.up('w'); a.wait(0.8); a.down('d'); a.wait(1.5); a.release(); a.wait(1); camera(); go(*STREET); say(D + 'fill -50 100 -72 -34 124 -20 air', D + 'forceload remove -52 -72 -32 -20')
def sway(a):
    """Back and forth on a strung chain, then on a hanging one, seen close from the side by the other player."""
    fit(a); say(D + 'forceload add -52 -72 -32 -20'); a.wait(1); say(*[D + c for c in ('fill -50 100 -72 -34 124 -20 air', 'fill -49 113 -34 -49 113 -34 iron_block', 'fill -35 113 -34 -35 113 -34 iron_block', 'fill -48 113 -34 -36 113 -34 chain[axis=x]', 'fill -42 122 -52 -42 122 -52 iron_block', 'fill -42 111 -52 -42 121 -52 chain')])
    camera(3.6, 0.6, -1)
    for z in (-33.6, -50.8):
        go(-41.5, 111.4, z, 180, 4); a.wait(1.2)
        for k in ('w', 's', 'w', 's', 'w', 's'): a.down(k); a.wait(0.85); a.up(k)
        a.wait(0.8)
    camera(); go(*STREET); say(D + 'fill -50 100 -72 -34 124 -20 air', D + 'forceload remove -52 -72 -32 -20')
def falls(a):
    """Dropping from higher and higher, run off or stepped off, onto the street: limp on both screens until it's down."""
    camera(4, 2, 5)
    for h, run in ((24, 0), (47, 1)):
        fit(a); y = 64 + h; say(D + f'fill -46 {y - 1} 4 -38 {y - 1} 12 white_concrete'); go(-42, y, 9, 180, 10); a.wait(1.2); past(a, lambda p: abs(p[1] - y) < 0.3)
        a.down(*(('shift', 'w') if run else ('w',))); past(a, lambda p: p[1] < y - 1, 4); a.release(); a.wait(1.2 + h / 14 + 2.6)
        say(D + f'fill -46 {y - 1} 4 -38 {y - 1} 12 air')
    camera(); go(*STREET)
def drops(a):
    """Swinging high up and letting go: off a strung chain, then a hanging one, then a jump off one: limp on both screens until it's down."""
    camera(4, 2, 5); fit(a); d = [D + c for c in ('fill -49 105 -40 -35 105 -40 chain[axis=x]', 'setblock -50 105 -40 iron_block', 'setblock -34 105 -40 iron_block', 'setblock -42 112 -20 iron_block', 'fill -42 101 -20 -42 111 -20 chain')]
    say(*d); a.wait(0.4)
    for z, y, how in ((-39.6, 103.4, 'ctrl'), (-18.8, 102, 'ctrl'), (-39.6, 103.4, 'space')):
        go(-41.5, y, z, 180, 4); a.wait(1.2); a.down('w'); a.wait(1.7); a.up('w'); a.tap(how, s=0.12, then=0.1); a.wait(5.2)
    camera(); go(*STREET); say(*[D + c for c in ('fill -50 105 -40 -34 105 -40 air', 'fill -42 101 -20 -42 112 -20 air')])
VIEWS = [(100, 112, -90, 130, 25), (0, 95, -92, 180, 20), (50, 118, -100, 180, 35), (0, 66, -100, 180, -10), (88, 66, -150.5, 90, -5), (48, 66, -150.5, 90, -5), (50, 66, -199, 0, -15), (86, 93.5, -178, 90, 12),
    (56, 90, -186, 90, 15), (32, 86, -170, 180, 5), (31, 86, -168, 200, 20), (12, 82, -139, 90, 5), (-14, 82, -122, 0, 0), (-45, 100, -110, 270, 30), (84, 88.6, -189, 0, 15), (33, 66, -174, 270, 0)]
def moved(v):
    """A place noted down when the grid was 100 (13 of street), where it is now it's 124 (25)."""
    def m(c): i, o = divmod(c + 206, 100); return -260 + 124 * i + (o * 25 / 13 if o < 13 else 25 + (o - 13) * 99 / 87)
    return (m(v[0]), v[1], m(v[2]), *v[3:])
def city(a):
    """Round the new blocks, one look after another (spectating)."""
    say('gamemode spectator LabA'); a.wait(0.3)
    for v in VIEWS: go(*moved(v)); a.wait(1.5)
    say('gamemode survival LabA'); go(*STREET)
# The buildings, up close: the old centre's street front, a side wall, an alley, over the arcade, the houses, the flats, the shops, the towers, the school.
FRONTS = lambda: [(cx(26), 74, -250, 0, -4), (cx(76), 70, -249, 20, -8), (cx(52), 84, cz(-12), -60, 8), (cx(35), 66, cz(20) , 0, -40), (cx(43), 80, cz(43), 90, -8), (cx(60), 66, cz(86) + 14, 180, -14),
    (wx(60), 70, cz(86) + 14, 180, -8), (-150, 72, -249, 130, -6), (-190, 90, -249, 0, 10), (-160, 70, -120, 45, 2), (0, 72, -90, 200, 4), (150, 70, 118, 160, 6), (150, 72, 240, -20, 4), (-140, 70, 118, 150, 6),
    (-172, 67, -119, -25, 2), (-190, 73, -122, 20, 14), (-201, 65.6, -115.5, 0, 0), (148, 72, 122, -35, 2), (240, 74, 150, 105, 2), (-55, 68, -58, 170, -4), (120, 67, 60, 90, 0), (cx(35), 72, -245, 45, -5)]
def fronts(a):
    """The buildings' faces, one look after another (spectating)."""
    say('gamemode spectator LabA'); a.wait(0.3)
    for v in FRONTS()[int(os.environ.get('FROM', 0)):]: go(*v); a.wait(1.6)
    say('gamemode survival LabA'); go(*STREET)
# Straight off a roof and down the wall: {name: (x, feet, z, facing)}, five or so in from the edge.
WALLS = lambda: {'office': (-217.5, 120, -227.5, 180), 'kizuna': (-86.5, 184, -227.5, 180), 'front': (cx(26), 84, cz(7), 180), 'side': (cx(9), 88, cz(4), -90), 'tiled': (cx(27), 84, cz(11), -90), 'services': (cx(27), 84, cz(14.5), -90), 'school': (-81.5, 79, -91.5, 0), 'flats': (164.5, 88, 150.3, 90)}
def rundown(a):
    """Off roofs at a sprint, looking down: down the wall on your feet, all the way, and out of it on the street."""
    camera(5, 1, 3)
    for name, (x, y, z, yaw) in WALLS().items():
        if os.environ.get('WALLS') and name not in os.environ['WALLS'].split(): continue
        go(x, y, z, yaw, 48); bring((x, y, z)); a.enter(); MARKS.append((name, time.time())); a.down('w', 'shift'); t = time.time(); rows = []
        while time.time() - t < 9:
            j = where(); rows.append((round(time.time() - t, 1), *(round(v, 1) for v in j)))
            if j[1] < 66: break
            time.sleep(0.1)
        a.wait(0.5); a.release(); a.wait(0.8); print(name, 'down' if where()[1] < 67 else 'STUCK', rows[::5][:14], rows[-1], flush=True)
    camera()
def mydeck(a):
    """A deck of flips, spins and flying kicks, thrown with three on LabA: what's thrown has to be what's in it. Then the air row, at one."""
    import subprocess, sys
    subprocess.run([sys.executable, 'deck.py', 'style', 'tenkyaku']); (lab.LAB / 'LabA/kata_trace/command').write_text('deck'); go(*STREET); a.wait(0.8)
    say(*[D + f'summon kata_core:dummy {STREET[0] + x} 64 {STREET[2] + z}' for x, z in ((3, 0), (2.4, 2.2), (2.4, -2.2))]); go(*STREET[:3], -90, 6); a.wait(1); MARKS.append(('crowd', time.time()))
    for _ in range(9): click(a, then=0.75)
    held(a); a.wait(0.5); held(a); a.wait(1); say('kata dummies clear', D + f'summon kata_core:dummy {STREET[0] + 3} 64 {STREET[2]}'); go(*STREET[:3], -90, 6); a.wait(0.8); MARKS.append(('air', time.time()))
    a.down('space'); a.tap('left', s=0.04, then=0.1); a.up('space')
    for _ in range(5): a.wait(0.3); a.tap('left', s=0.04, then=0)
    a.wait(2); say('kata dummies clear')
    subprocess.run([sys.executable, 'deck.py', 'style', 'taijutsu']); (lab.LAB / 'LabA/kata_trace/command').write_text('deck')
# Every way up and over that TownWays lays, one look each.
WAYS = [(-85, 112, -92, 135, 25), (-99, 66, -118, 110, -5), (-98, 88, -92, 180, 5), (104, 98, -118, 180, 12), (-99, 70, -124, 180, 0), (100, 69, -40, 180, 0), (-170, 70, -99, 90, 0), (55, 70, -99, 90, 0), (-98, 66, -187, -90, 0), (-86, 65, -188.5, 80, -35), (-74, 190, -172, 135, 25),
        (-18, 74, 3, 33, 5), (193, 74, -159, 129, 5), (167, 72, -57, 129, 5), (121, 71, 59, -129, 5), (-1, 71, -73, -129, 0), (-101, 73, -39, -129, 5), (-145, 74, -125, 143, 5), (-82, 67, -173, -90, 10), (-116, 66, -121, 100, 0), (-60, 150, -60, 140, 25)]
def ways(a):
    say('gamemode spectator LabA'); a.wait(0.3)
    for v in WAYS: go(*moved(v)); a.wait(1.4)
    say('gamemode survival LabA'); go(*STREET)
# Your Look, as a player would go through it: MENU is where to click, in the window's own pixels ("x,y x,y ...").
def menu(a):
    import ctypes
    go(*STREET); a.wait(1); a.tap('esc', then=1.5); MARKS.append(('menu', time.time())); l, t = a.rect()[:2]
    for at in os.environ.get('MENU', '').split():
        x, y = map(int, at.split(',')); ctypes.windll.user32.SetCursorPos(l + x, t + y); a.wait(.25); a.tap('left', then=1.2)
    a.wait(.5); a.tap('esc', then=.6)
# Each kind of soul asleep in the chest, close to, in Focus; then a colour changed while the other one watches (one of the newer ones: aqua), out and in view again.
def souls(a):
    go(*STREET); a.wait(1)
    for s in 'blaze shroud night cinder storm void infinity dragon bloom'.split():
        a.type('/aura ' + s); a.type('/aura ' + dict(x.split(':') for x in os.environ.get('AURAS', '').split() if ':' in x).get(s, 'gold')); MARKS.append(('soul ' + s, time.time())); a.tap('side', then=2.0)
def tints(a):
    go(*STREET); a.wait(1); camera(-1.4, 0.4, 3.2); a.type('/aura shroud'); a.type('/aura gold'); a.tap('v', s=.4, then=1.2)
    for c in ('aqua', 'venom', 'midnight', 'ink'): a.type('/aura ' + c); MARKS.append((c, time.time())); a.wait(1.2)
    say('execute as LabB run spectate', D + 'tp LabB 300 200 300'); a.wait(2.5); bring(); MARKS.append(('back', time.time())); a.wait(1.5); a.tap('v', s=.1, then=.5); camera()
# Up everything, really climbed: from its foot, forward held, till they're on top of it.
def climbs(a):
    camera(-3, 2, 4)
    def up(name, frm, yaw, there, most, then=()):
        go(*frm, yaw, 0); a.wait(1.2); bring(frm); past(a, lambda p: abs(p[0] - frm[0]) + abs(p[2] - frm[2]) < 1.5, 2); MARKS.append((name, time.time())); a.tap('f', then=.4) if then else None; a.down('w'); ok = past(a, there, most); a.release(); a.wait(.5); j = where(); print(name, 'OK' if ok and there(j) else 'MISSED', [round(v, 1) for v in j], flush=True)
    only = os.environ.get('CLIMBS', '').split(); r = lambda n: not only or n in only
    if r('gym'): up('gym', (6.5, 64, -94.5), -90, lambda p: p[1] > 74.9 and p[0] > 7, 9)
    if r('hut'): up('hut', (-194.5, 96, -229.5), 90, lambda p: p[1] > 103.9 and p[0] < -196.2, 8)
    if r('plant'): up('plant', (-199.2, 64, -228.5), -90, lambda p: p[0] > -196, 4, True)
    if r('scaffold'): up('scaffold', (-163.5, 64, -146.5), -90, lambda p: p[1] > 67.9 and p[0] > -163, 5)
    if r('hoist'): up('hoist', (-139.5, 96, -159.5), -90, lambda p: p[1] > 103.9, 8)
    if r('steel'): up('steel', (-154.5, 84, -156.5), 90, lambda p: p[1] > 87.9 and p[0] < -155, 5)
    if r('bridge'): leg(a, 'bridge', (-146, 64, -168.5), -90, [], lambda p: p[0] > -114 and p[1] > 68.9, 8)
    camera()
# The other screen brought along to where LabA has gone (a watcher more than a few chunks off loses the camera it rides).
def bring(at=None):
    x, y, z = at or where() or STREET; say('execute as LabB run spectate', D + f'tp LabB {x} {y + 2} {z + 3}'); time.sleep(2); say(D + 'spectate @e[tag=cam,limit=1] LabB'); time.sleep(.4)
# The run to school, a roof at a time (x, z of lots as TownCity has them): where from, facing, what's pressed, where it should get to.
LANES = ((15, 18, 3), (33, 37, 3), (50, 53, 3), (68, 72, 3)), ((18, 21, 4), (38, 47, 4), (64, 67, 4))
def spread(o, lanes): return o + sum(by * min(1, max(0, (o - p) / (q - p))) for p, q, by in lanes)
def cx(o): return 13 + spread(o, LANES[0])     # the east block of the old centre
def wx(o): return -111 + spread(o, LANES[0])   # the west one
def cz(o): return -235 + spread(o, LANES[1])
def still(a):
    """Out of whatever the last leg ended in (a roll carries on over being put somewhere else)."""
    for _ in range(12):
        j = where(); a.wait(.15); k = where()
        if j and k and abs(j[0] - k[0]) + abs(j[1] - k[1]) + abs(j[2] - k[2]) < .02: a.wait(.3); return
def leg(a, name, frm, yaw, keys, there, most=5):
    still(a); go(*frm, yaw, 5); a.wait(1.0); past(a, lambda p: abs(p[0] - frm[0]) + abs(p[2] - frm[2]) < 1.5, 2)
    a.down('w', 'shift')
    for test, key, hold in keys:
        past(a, test, 5)
        if key: a.tap(key, s=hold, then=0)
    ok = past(a, there, most); a.release(); a.wait(0.7); j = where(); print(name, 'OK' if ok and there(j) else 'MISSED', [round(v, 1) for v in j], flush=True)
def legs(a, only=None):
    r = lambda n: only is None or n in only
    say('execute as LabA run story'); a.wait(1.6)
    if r('jump'): leg(a, 'jump', (cx(78.5), 92, cz(14.5)), 90, [(lambda p: p[0] < cx(73) - 1.8, 'space', .08)], lambda p: p[0] < cx(67.5) and 87.5 < p[1] < 89.5)
    if r('vault'): leg(a, 'vault', (cx(66.5), 88, cz(9.5)), 90, [], lambda p: p[0] < cx(56.5) and p[1] > 87.5)
    if r('climb'): leg(a, 'climb', (cx(54.8), 88, cz(9.5)), 90, [(lambda p: p[0] < cx(51.8), 'space', .1)], lambda p: p[0] < cx(49.5) and p[1] > 91.5)
    if r('slide'): leg(a, 'slide', (cx(48.5), 92, cz(9.5)), 90, [(lambda p: p[0] < cx(47.2), 'ctrl', .7)], lambda p: p[0] < cx(42.5) and p[1] > 91.5)
    if r('drop'): leg(a, 'drop', (cx(42), 92, cz(9.5)), 90, [(lambda p: p[0] < cx(38) - 2.2, 'space', .08), (lambda p: p[1] < 88.4, 'ctrl', .4)], lambda p: p[0] < cx(32.5) and 83.5 < p[1] < 85.5)
    if r('alley'): leg(a, 'alley', (cx(30), 84, cz(6.5)), 0, [(lambda p: p[2] > cz(17) + 2.2, 'space', .08)], lambda p: p[2] > cz(22) and p[1] > 83.5)
    if r('wall'): leg(a, 'wall', (cx(27.6), 84, cz(26.5)), -4, [(lambda p: p[2] > cz(37) + 1.8, 'space', .08)], lambda p: p[2] > cz(48) and p[1] > 79.5); a.wait(1.4); print('  rolled to', where(), flush=True)
    if r('next'): leg(a, 'next', (cx(24.5), 80, cz(55.5)), 90, [(lambda p: p[0] < cx(19) - 1.2, 'space', .08)], lambda p: p[0] < cx(14.8) and p[1] > 79.5)
    if r('chain'): leg(a, 'chain', (cx(13), 80, cz(55.5)), 90, [(lambda p: p[0] < 6.9, 'space', .08), (lambda p: p[0] < -1.4, 'space', .08)], lambda p: p[0] < -5 and p[1] > 79.5)
    if r('pipe'): leg(a, 'pipe', (wx(79.5), 80, cz(55.5)), 0, [(lambda p: p[2] > cz(63) + 2.2, 'space', .08)], lambda p: p[2] > cz(68) and p[1] > 79.5)
    if r('two'): leg(a, 'two', (wx(79.5), 80, cz(69.5)), 0, [(lambda p: p[2] > -118.7, 'space', .08), (lambda p: p[2] > -111.6, 'space', .08), (lambda p: p[2] > -103.4, 'space', .08)], lambda p: p[2] > -100 and p[1] > 78.5, 6)
def route(a):
    go(cx(78.5), 92, cz(14.5), 90, 5); a.wait(1); camera(5, 3, 3); bring(); a.enter()
    if os.environ.get('FLIPS'): a.wait(.4); a.type('/kfx flips ' + os.environ['FLIPS']); a.wait(.5)
    legs(a, os.environ.get('LEGS', '').split() or None); camera()
# Home: the room as the story opens, looking about it.
def home(a):
    say('execute as LabA run story'); a.wait(1.2); x, y, z = cx(77.5), 88, cz(8)
    for yaw in (20, 110, 200, 290): go(x, y, z, yaw, 8); a.wait(1)
# Every leap a flip: the gap between C1 and C0 over and over, then the drop from A2 to A1.
def flips(a):
    go(cx(24.5), 80, cz(55.5), 90, 5); a.wait(1.2); camera(-1, 1, 6); bring(); a.enter(); a.wait(.4); a.type('/kfx flips always'); a.wait(.5)
    if os.environ.get('LIT'): a.type('/aura ' + os.environ['LIT']); a.tap('v', s=0.4, then=0.8)
    for n in range(3): leg(a, 'flip%d' % n, (cx(24.5), 80, cz(55.5)), 90, [(lambda p: p[0] < cx(19) - .4, 'space', .08)], lambda p: p[0] < cx(14.8) and p[1] > 79.5, 2)
    camera(-5, 1, 1)
    for n in range(3): leg(a, 'wall%d' % n, (cx(27.9), 84, cz(26.5)), -2, [(lambda p: p[2] > cz(37) + .6, 'space', .08)], lambda p: p[2] > cz(48) and p[1] > 79.5, 3)
    a.type('/kfx flips rare'); camera()
# Vaults with little or nothing behind them, on a platform of its own in the air (y 120): a wall with floor to 2, 4 and 12 past it, one right on the edge, a rail on the edge.
def vaults(a):
    y = 120; say(D + f'fill 0 {y - 1} -60 40 {y + 4} -20 air')
    for i, (far, what) in enumerate(((2, "smooth_stone"), (4, 'smooth_stone'), (12, 'smooth_stone'), (0, 'smooth_stone'), (0, 'iron_bars'))):
        z = -56 + i * 8; say(D + f'fill 0 {y - 1} {z} {20 + far} {y - 1} {z + 4} white_concrete', D + f'fill 20 {y} {z} 20 {y} {z + 4} {what}')
    go(8, y, -53.5, -90, 5); a.wait(1.2); camera(1, 1.5, -7); bring(); a.enter(); a.wait(.4)
    for i, n in enumerate(('floor2', 'floor4', 'floor12', 'edge', 'railedge')):
        go(8, y, -53.5 + i * 8, -90, 5); a.wait(.8); past(a, lambda p: abs(p[0] - 8) < 1, 2); a.down('w', 'shift'); past(a, lambda p: p[0] > 20.6, 3); a.wait(.35); a.release(); a.wait(.9)
        j = where(); print(n, 'OK' if j[1] > y - 3 else 'FELL', [round(v, 1) for v in j], flush=True)
    camera(); say(D + f'fill 0 {y - 1} -60 40 {y + 4} -20 air')
# Hanging about on an edge, seen by the other player: caught, along it both ways, up; then bars on an edge from both sides.
def ledges(a):
    y = 120; say(D + f'fill 0 {y - 8} -60 30 {y + 4} -40 air', D + f'fill 10 {y - 6} -56 24 {y - 1} -46 white_concrete', D + f'fill 10 {y} -51 10 {y} -46 iron_bars[north=true,south=true]', D + f'fill 0 {y - 4} -56 6 {y - 4} -46 stone')
    say('gamerule doImmediateRespawn true', 'kill LabA'); a.wait(2.2); say('gamerule doImmediateRespawn false')  # (a fall in the last run: whole again)
    go(3, y - 3, -54.5, -90, -20); a.wait(1.2); camera(-1.6, .9, -3.4); bring((3, y - 3, -54.5)); a.enter(); a.wait(.4)
    def up(z):
        go(4, y - 3, z, -90, -15); a.wait(.8); past(a, lambda p: abs(p[0] - 4) < 1, 2); a.down('w', 'shift'); past(a, lambda p: p[0] > 5.2, 2); a.tap('space', s=.08, then=0)
    go(9.5, y - 1.2, -54.5, -90, -10); a.tap('space', s=.07, then=0); a.wait(1.4); print('hang', where(), flush=True)
    a.down('d'); a.wait(1.2); a.release(); a.wait(.3); a.down('a'); a.wait(1.2); a.release(); a.wait(.4); print('along', where(), flush=True)
    for yaw in (110, -220, 110): a.turn(yaw); a.wait(.7)
    a.down('w'); a.wait(.5); a.release(); a.wait(.9); print('up', where(), flush=True)
    go(9.5, y - 1.2, -48.5, -90, -10); a.tap('space', s=.07, then=0); a.wait(1.2); print('hang under bars', where(), flush=True); a.down('w'); a.wait(1.3); a.release(); a.wait(.6); print('over bars from below', where(), flush=True)
    go(17, y, -48.5, 90, 5); a.wait(.8); a.down('w', 'shift'); a.wait(1.9); print('off the roof over bars', where(), flush=True); a.wait(.8); a.release(); a.wait(.6); print('after', where(), flush=True)
    go(*STREET, 0, 0); camera()
# Squared up in each art, switched on the spot: the stance is the art's, on both screens.
def arts(a):
    import subprocess, sys
    go(*STREET, -90, 0); a.wait(1); say('execute as LabA at LabA run kata dummy'); a.wait(2.4); camera(.2, 1.0, -3.4); bring(STREET); a.enter(); a.wait(.4); a.tap('r', then=.6)
    for st in ('taijutsu', 'senpu', 'tenkyaku'):
        subprocess.run([sys.executable, 'deck.py', 'style', st], check=True, stdout=subprocess.DEVNULL); (lab.LAB / 'LabA/kata_trace/command').write_text('deck')
        a.wait(2.6); a.tap('left', s=.05, then=1.1); a.down('d'); a.wait(.7); a.up('d'); a.wait(.5); a.down('a'); a.wait(.6); a.up('a'); a.wait(.3)
    say('execute as LabA at LabA run kata dummies clear'); camera()
# Along the top of a strung chain: dropped onto it, stood, walked to the end third, run back, off it.
def treads(a):
    say('gamerule doImmediateRespawn true'); fit(a); say('gamerule doImmediateRespawn false', D + 'forceload add -52 -72 -32 -20'); a.wait(1); say(*[D + c for c in ('fill -50 100 -72 -34 124 -20 air', 'fill -50 113 -34 -50 113 -34 iron_block', 'fill -35 113 -34 -35 113 -34 iron_block', 'fill -49 113 -34 -36 113 -34 chain[axis=x]')])
    camera(.2, .9, 4.6); go(-47.5, 114.5, -33.5, -90, 12); a.wait(1.4); bring((-47.5, 114.5, -33.5)); a.enter(); a.wait(1.2); print('stood', where(), flush=True)
    a.down('w'); a.wait(1.35); a.up('w'); a.wait(1.3); print('middle', where(), flush=True)
    a.down('w'); a.wait(1.1); a.up('w'); a.wait(.5); print('end', where(), flush=True); go(-38, 114.2, -33.5, 90, 12); a.wait(.6)
    a.down('shift', 'w'); a.wait(.45); a.tap('space', s=.08, then=0); a.wait(.25); a.wait(.9); a.release(); a.wait(.8); print('bounded along', where(), flush=True)
    go(-42.5, 114.2, -33.5, 0, 12); a.wait(1); a.tap('ctrl', s=.08, then=0); a.wait(1.2); print('under', where(), flush=True)
    go(-42.5, 114.2, -33.5, 0, 12); a.wait(1); a.down('w'); a.tap('space', s=.08, then=0); a.wait(.4); print('off the side', where(), flush=True); a.release(); a.wait(.4)
    camera(); go(*STREET); say(D + 'fill -50 100 -72 -34 124 -20 air', D + 'forceload remove -52 -72 -32 -20')
SCENES = {f.__name__: f for f in (npcthrow, kinetic, cracks, faroff, rolls, players, pace, charge, edges, launch, fronts, rundown, mydeck, hands, slip, runs, chase, floored, spam, runpunch, pummel, rollout, jumped, stand, walk, yard, talk, comeback, cover, thrown, hurled, air, budokan, bout, survive, teams, ungiven, again, lines, frames, aura, focus, opening, push, wild, flood, eggs, seats, soulfall, duel, ranks, guards, space, stroll, mashed, slipped, sense, ways, souls, tints, climbs, menu, reach, bow, finish, swing, spans, sway, falls, drops, city, route, flips, home, vaults, ledges, arts, treads, slams)}

def sheet(run, name, t0, t1, n=24, half='B', cols=4, w=480):
    out = lab.LAB / 'runs' / run; v = cv2.VideoCapture(str(out / 'raw.mp4')); fps = v.get(5); t = []
    for s in np.linspace(t0, t1, n):
        v.set(1, int(s * fps)); ok, f = v.read()
        if not ok: break
        h = f.shape[1] // 2; f = cv2.resize(f[:, :h] if half == 'A' else f[:, h:], (w, int(w * 9 / 16)), interpolation=cv2.INTER_AREA)
        cv2.putText(f, f'{s - t0:.2f}', (6, 20), 0, 0.6, (0, 0, 255), 2); t.append(f)
    while len(t) % cols: t.append(np.zeros_like(t[0]))
    p = out / f'{name}_{half}.png'; cv2.imwrite(str(p), np.vstack([np.hstack(t[i:i + cols]) for i in range(0, len(t), cols)])); print(p)

def main(run, names):
    out = lab.LAB / 'runs' / run; out.mkdir(parents=True, exist_ok=True)
    P = [play.Player(int((lab.LAB / n / 'pid').read_text())) for n in ('LabA', 'LabB')]; a, b = P; OTHER[:] = [b]
    play.place(a, 0, 360); play.place(b, 1280, 360); camera(); clean(); go(*STREET)
    say(D + 'gamerule doDaylightCycle false', D + 'time set 6000', 'gamerule doDaylightCycle false', 'time set 6000', 'weather clear 1000000', 'gamerule sendCommandFeedback false', 'gamemode adventure LabA', 'gamemode spectator LabB', D + 'kill @e[tag=cam]', D + f'summon item_display {STREET[0]} 66 {STREET[2] - 3} {{teleport_duration:3,Tags:["cam"]}}', D + f'tp LabB {STREET[0]} 66 {STREET[2] - 3}')
    time.sleep(1.5); say(D + 'spectate @e[tag=cam,limit=1] LabB'); session.clear_menu(b); a.enter(); session.clear_menu(a); say('kata aura give LabA all'); say(D + 'fill -50 64 3 -38 68 3 air'); [a.type('/kfx frames ' + os.environ['FRAMES']) for _ in (0,) if 'FRAMES' in os.environ]; marks, why = [], None
    try:
        with play.Recorder(P, out / 'raw.mp4') as r:
            session.trace('start'); a.wait(0.3)
            t0 = time.time() - r.now()
            for n in names: clean(); t = r.now(); SCENES[n](a); marks.append([n, round(t, 2), round(r.now(), 2)])
    except play.Stopped as e: why = str(e)
    finally: a.release(); b.release(); session.trace('stop'); play.unplace(a); play.unplace(b)
    (out / 'marks.json').write_text(json.dumps({'marks': marks, 'stopped': why})); print(marks, why or ''); print('looks:', *[f'{k} {t - t0:.1f}' for k, t in MARKS])
    time.sleep(1); f = max((lab.LAB / 'LabB/kata_trace').glob('*anomal*'), key=lambda x: x.stat().st_mtime, default=None)
    if f: print('flow:', *[f'{int(l[1][:-2]) / 1000:.1f}s #{l[2]} {l[4].strip()}' for l in (x.split('\t') for x in f.read_text(errors='ignore').splitlines()) if len(l) > 4 and l[4].split()[0] in ('FLOW', 'TURN', 'BREAK', 'COVER')], sep=' | ')
    t = max((lab.LAB / 'LabA/kata_trace').glob('trace*'), key=lambda x: x.stat().st_mtime); was = None; jumps = []
    for l in t.open():
        if '"who":"me"' not in l: continue
        try: j = json.loads(l)
        except ValueError: continue
        v = j['vel']; sp = (v[0] ** 2 + v[2] ** 2) ** 0.5
        if j['move'] and not j['ground']: jumps.append((round(j['ms'] / 1000, 1), round(sp * 20, 1)))
        was = sp
    if jumps: print('air strikes: fastest', max(x[1] for x in jumps), 'blocks a second')
    for n, s, e in marks: sheet(run, n, s, e); sheet(run, n, s, e, half='A')
if __name__ == '__main__': main(sys.argv[1], sys.argv[2:])
