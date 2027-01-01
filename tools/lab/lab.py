"""Kata lab: a private local server and test clients, started apart from the real game.

  python lab.py setup              make (or refresh) the lab folder from the installed Kata copy and dist/
  python lab.py server             run the server (127.0.0.1 only, test names allowed); commands: write to <lab>/server/console.in
  python lab.py client <name> [fps]run a windowed client that joins it as <name> ([fps]: its frame limit)
  python lab.py say <command>      send a command to the server's console

The lab folder is KATA_LAB, or kata-lab beside the repo. Nothing in the installed copy is changed, and no
account is used: the names only work on this server.
"""
import json, os, shutil, subprocess, sys, threading, time, uuid, hashlib, zipfile
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
LAB = Path(os.environ.get('KATA_LAB') or REPO.parent / 'kata-lab')
KIZ = Path(os.environ['APPDATA']) / 'Kizuna Launcher'
MC, INST, SERV = KIZ / 'minecraft', KIZ / 'instances' / 'kata-dev', KIZ / 'servers' / 'kata-dev'
JAVA = MC / 'runtimes' / 'java-runtime-delta' / 'bin' / 'java.exe'
VER = 'fabric-loader-0.17.2-1.21.1'
PORT = 25599
TOWN = os.environ.get('KATA_TOWN') == '1'
CLIENT_MODS = ('fabric-api', 'sodium-fabric', 'iris', 'ImmediatelyFast')
# (In town, what the real server runs as well: its chunk mods load and wait for chunks their own way.)
SERVER_MODS = ('fabric-api', 'c2me', 'vmp') if TOWN else ('fabric-api',)

def all_cores():
    """Something on the PC can pin what's started here to two threads; the game inherits this one's."""
    import ctypes
    k = ctypes.WinDLL('kernel32'); k.GetCurrentProcess.restype = ctypes.c_void_p
    k.SetProcessAffinityMask.argtypes = [ctypes.c_void_p, ctypes.c_size_t]
    k.SetProcessAffinityMask(k.GetCurrentProcess(), (1 << os.cpu_count()) - 1)

def copy(src, dst):
    dst.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(src, dst)

def mods(src, dst, wanted):
    if dst.exists(): shutil.rmtree(dst)
    dst.mkdir(parents=True)
    for j in src.glob('*.jar'):
        if j.name.startswith(wanted): copy(j, dst / j.name)
    # Kata Core alone: kata.jar would build its whole town on the blank world first.
    # (The one build.py made here if there is one, else CI's. KATA_JAR names another, to compare builds.)
    mine = LAB / 'built' / 'kata-core.jar'
    copy(Path(os.environ.get('KATA_JAR') or (mine if mine.exists() else REPO / 'dist' / 'kata-core.jar')), dst / 'kata-core.jar')
    # The town (KATA_TOWN=1, after build.py town): the server's own mod too, on a world of its own.
    if TOWN: copy(LAB / 'built' / 'kata.jar', dst / 'kata.jar')

def setup():
    s = LAB / 'server'
    mods(SERV / 'mods', s / 'mods', SERVER_MODS)
    for d in ('libraries', 'versions', '.fabric'):
        if not (s / d).exists(): shutil.copytree(SERV / d, s / d)
    for j in SERV.glob('fabric-server*.jar'): copy(j, s / 'server.jar')
    copy(SERV / 'eula.txt', s / 'eula.txt')
    flat = {'layers': [{'block': 'minecraft:bedrock', 'height': 1}, {'block': 'minecraft:white_concrete', 'height': 3}], 'biome': 'minecraft:plains', 'features': False, 'lakes': False, 'structure_overrides': []}
    (s / 'server.properties').write_text('\n'.join([
        f'server-port={PORT}', 'server-ip=127.0.0.1', 'online-mode=false', 'enforce-secure-profile=false', 'level-type=minecraft\\:flat',
        'generator-settings=' + json.dumps(flat, separators=(',', ':')).replace(':', '\\:'), 'generate-structures=false', 'spawn-monsters=false',
        'spawn-animals=' + ('true' if os.environ.get('KATA_TOWN') else 'false'), 'allow-flight=true', 'view-distance=8', 'simulation-distance=6', 'spawn-protection=0', 'max-players=8', 'max-tick-time=-1', 'motd=Kata lab', 'sync-chunk-writes=false']) + '\n')
    print('lab ready in', LAB)

def offline(name):
    h = bytearray(hashlib.md5(('OfflinePlayer:' + name).encode()).digest())
    h[6] = h[6] & 0x0f | 0x30; h[8] = h[8] & 0x3f | 0x80
    return str(uuid.UUID(bytes=bytes(h)))

def allowed(lib):
    ok = 'rules' not in lib
    for r in lib.get('rules', []):
        if 'os' not in r or r['os'].get('name') == 'windows': ok = r['action'] == 'allow'
    return ok

def classpath():
    v = MC / 'versions' / VER
    seen, cp = set(), []
    for f in (f'{VER}.json', '1.21.1.json'):
        for l in json.loads((v / f).read_text())['libraries']:
            if not allowed(l): continue
            g, a, ver, *cl = l['name'].split(':')
            if cl and cl[0].endswith(('arm64', 'x86')): continue
            key = (g, a, *cl)
            if key in seen: continue
            seen.add(key)
            p = MC / 'libraries' / Path(*g.split('.')) / a / ver / ('-'.join([a, ver, *cl]) + '.jar')
            if not p.exists(): raise SystemExit(f'missing library {p}')
            cp.append(str(p))
    return cp + [str(v / f'{VER}.jar')]

def client(name, fps=120, w=1280, h=720):
    g = LAB / name
    mods(INST / 'mods', g / 'mods', CLIENT_MODS)
    if os.environ.get('LAB_REPLAY'): [copy(j, g / 'mods' / j.name) for j in (INST / 'mods').glob('replaymod*.jar')] # (LAB_REPLAY=1: Replay Mod too, to film or watch one)
    if not (g / 'config').exists(): shutil.copytree(INST / 'config', g / 'config')
    # The owner's own keys and options, but windowed, and running on when it isn't in front.
    put = {'fullscreen': 'false', 'pauseOnLostFocus': 'false', 'renderDistance': '8', 'maxFps': str(fps), 'guiScale': '2', 'chatVisibility': '1', 'enableVsync': 'false', 'graphicsMode': '1', 'renderClouds': '"false"', 'biomeBlendRadius': '0', 'mipmapLevels': '4', 'simulationDistance': '6', 'soundCategory_master': '0.0'}
    put |= dict(k.split('=') for k in os.environ.get('LAB_KEYS', '').split(',') if k) # (a key of its own for a script to press: LAB_KEYS=key_key.kata_core.focus=key.keyboard.right.bracket)
    if (g / 'resourcepacks' / 'live').exists():  # (shaders and textures being worked on: F3+T has them again, no build)
        put['resourcePacks'] = '["vanilla","fabric","file/live"]'
    for kv in filter(None, os.environ.get('LAB_KEYS', '').split(',')):  # (Windows lets go of a posted Shift by itself: LAB_KEYS=key_key.sprint=key.keyboard.y)
        put[kv.split('=')[0]] = kv.split('=')[1]
    out = [l for l in (INST / 'options.txt').read_text().splitlines() if l.split(':')[0] not in put]
    (g / 'options.txt').write_text('\n'.join(out + [f'{k}:{v}' for k, v in put.items()]) + '\n')
    (g / 'natives').mkdir(exist_ok=True)
    iris = g / 'config' / 'iris.properties'
    # (LAB_SHADERS=<a pack in its shaderpacks folder>: for filming.)
    pack = os.environ.get('LAB_SHADERS', ''); iris.write_text(f'enableShaders=true\nshaderPack={pack}\n' if pack else 'enableShaders=false\n')
    n = str(g / 'natives')
    index = VER if (MC / 'assets' / 'indexes' / f'{VER}.json').exists() else '17'
    args = [str(JAVA), '-Dkata.stay=true', f"-Dkata.stance={os.environ.get('KATA_STANCE', '0')}", '-Xmx4G', '-XX:+UseG1GC', '-DFabricMcEmu=net.minecraft.client.main.Main', f'-Djava.library.path={n}', f'-Dorg.lwjgl.system.SharedLibraryExtractPath={n}',
        '-cp', os.pathsep.join(classpath()), 'net.fabricmc.loader.impl.launch.knot.KnotClient', '--username', name, '--version', VER, '--gameDir', str(g),
        '--assetsDir', str(MC / 'assets'), '--assetIndex', index, '--uuid', offline(name), '--accessToken', '0', '--userType', 'legacy', '--versionType', 'lab', '--quickPlayMultiplayer', f'127.0.0.1:{PORT}', '--width', str(w), '--height', str(h)]
    if os.environ.get('LAB_OWN') == '1': # (LAB_OWN=1: in by Kata's own way, its intro and its own connecting, as players do; to the lab's server, never the real one)
        f = g / 'config/kata/address.txt'; f.parent.mkdir(parents=True, exist_ok=True); f.write_text(f'127.0.0.1:{PORT}')
        i = args.index('--quickPlayMultiplayer'); del args[i:i + 2]; args.remove('-Dkata.stay=true')
    if os.environ.get('LAB_REPLAY') == 'watch': i = args.index('--quickPlayMultiplayer'); del args[i:i + 2] # (LAB_REPLAY=watch: at the title, nobody's server joined)
    with open(g / 'client.log', 'w') as log:
        p = subprocess.Popen(args, cwd=g, stdout=log, stderr=subprocess.STDOUT)
        (g / 'pid').write_text(str(p.pid))
        raise SystemExit(p.wait())

def server():
    s = LAB / 'server'
    mods(SERV / 'mods', s / 'mods', SERVER_MODS)
    box = s / 'console.in'
    box.write_text('')
    f = s / 'server.properties'; keep = [l for l in f.read_text().splitlines() if not l.startswith(('level-name=', 'max-tick-time=', *(('view-distance=', 'simulation-distance=') if TOWN else ())))]
    f.write_text('\n'.join(keep + ['level-name=' + ('town' if TOWN else 'world')] + (['max-tick-time=60000', 'view-distance=10', 'simulation-distance=10'] if TOWN else ['max-tick-time=-1'])) + '\n')
    p = subprocess.Popen([str(JAVA), '-Xmx6G', '-jar', 'server.jar', 'nogui'], cwd=s, stdin=subprocess.PIPE, text=True)
    def feed():
        at = 0
        while p.poll() is None:
            t = box.read_text()
            if len(t) > at and t.endswith('\n'):
                p.stdin.write(t[at:]); p.stdin.flush(); at = len(t)
            time.sleep(0.05)
    threading.Thread(target=feed, daemon=True).start()
    raise SystemExit(p.wait())

def say(cmd):
    with open(LAB / 'server' / 'console.in', 'a') as f: f.write(cmd + '\n')

if __name__ == '__main__':
    all_cores()
    a = sys.argv[1:]
    {'setup': setup, 'server': server, 'client': client, 'say': lambda *w: say(' '.join(w))}[a[0]](*a[1:])
