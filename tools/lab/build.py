"""Builds Kata Core here and puts it in the lab's clients and server (dist/ is left to CI).  python build.py [town]: the server's mod on top of it as well"""
import os, shutil, subprocess, sys
import lab
lab.all_cores()
g = lab.LAB / 'gradle' / 'gradle-8.12' / 'bin' / 'gradle.bat'
env = dict(os.environ, JAVA_HOME=os.environ.get('LAB_JDK', r'C:\Program Files\Java\jdk-21'))
r = subprocess.run([str(g), 'build', '--console=plain', '-q'], cwd=lab.REPO / 'kata-core', env=env)
if r.returncode: sys.exit(r.returncode)
jar = next(j for j in (lab.REPO / 'kata-core' / 'build' / 'libs').glob('kata-core-*.jar') if 'sources' not in j.name)
(lab.LAB / 'built').mkdir(exist_ok=True); shutil.copy2(jar, lab.LAB / 'built' / 'kata-core.jar'); print('built', jar.stat().st_size)
if 'town' in sys.argv:
    r = subprocess.run([str(g), 'build', '--console=plain', '-q', '-PkataCore=' + str(lab.LAB / 'built' / 'kata-core.jar').replace('\\', '/')], cwd=lab.REPO / 'kata-mod', env=env)
    if r.returncode: sys.exit(r.returncode)
    jar = max((j for j in (lab.REPO / 'kata-mod' / 'build' / 'libs').glob('kata-*.jar') if 'sources' not in j.name), key=lambda j: j.stat().st_mtime)
    shutil.copy2(jar, lab.LAB / 'built' / 'kata.jar'); print('built the town', jar.stat().st_size)
