"""Every soul (or, with `auras`, every rarer aura on a body) drawn without the game:  python soulsheet.py out.png [auras]   (after build.py: it uses what that compiled)"""
import glob, os, re, subprocess, sys, pathlib
import lab
home = pathlib.Path.home() / '.gradle/caches'; R = lab.REPO; out = lab.LAB / 'sheet'; out.mkdir(exist_ok=True)
jars = [p for p in glob.glob(str(home / 'fabric-loom/minecraftMaven/net/minecraft/minecraft-merged/*/*.jar')) + glob.glob(str(home / 'modules-2/files-2.1/**/*.jar'), recursive=True) if 'sources' not in p]
auras = 'auras' in sys.argv; core, mod = R / 'kata-core', R / 'kata-mod'; cl = 'src/main/java/net/pglol/kata/client/'
own = [core / cl / f'{n}.java' for n in ('Souls', 'Pixels', 'Spirit')] + [R / 'tools/lab/SoulSheet.java']
if auras: own += list((mod / 'src/main/java/net/pglol/katamod/client').glob('Aura*.java')) + [R / 'tools/lab/AuraSheet.java']
if auras: # (what it's drawn with in the game can't be made without the game)
    a = (mod / 'src/main/java/net/pglol/katamod/client/Aura.java').read_text(encoding='utf8'); a = re.sub(r'(private static final RenderLayer \w+ = ).*?\n    \}\)?[^\n]*;\n', r'\1null;\n', a, flags=re.S)
    (out / 'Aura.java').write_text(a, encoding='utf8'); own = [p for p in own if p.name != 'Aura.java'] + [out / 'Aura.java']
cp = os.pathsep.join([str(out), str(core / 'build/classes/java/main'), str(mod / 'build/classes/java/main'), str(core / 'build/resources/main')] + [p for p in glob.glob(str(core / '.gradle/loom-cache/remapped_mods/**/*.jar'), recursive=True) if 'sources' not in p] + jars)
jdk = pathlib.Path(os.environ.get('LAB_JDK', r'C:\Program Files\Java\jdk-21')) / 'bin'
(out / 'args').write_text('-cp "' + cp.replace('\\', '/') + '"\n')
r = subprocess.run([str(jdk / 'javac'), '@' + str(out / 'args'), '-nowarn', '-proc:none', '-d', str(out)] + [str(p) for p in own], capture_output=True, text=True)
if r.returncode: sys.exit(r.stderr[:4000])
sys.exit(subprocess.run([str(jdk / 'java'), '@' + str(out / 'args'), 'net.pglol.katamod.client.AuraSheet' if auras else 'net.pglol.kata.client.SoulSheet'] + [a for a in sys.argv[1:] if a != 'auras']).returncode)
