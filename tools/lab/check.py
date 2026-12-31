"""Builds the mods of the checkout it's in, and leaves everyone else's alone (nothing is put in the lab):  python tools/lab/check.py [core]
Two at a time on the whole PC; the rest wait their turn."""
import contextlib, msvcrt, os, pathlib, subprocess, sys, tempfile, time
REPO = pathlib.Path(__file__).resolve().parents[2]
GRADLE = pathlib.Path(os.environ.get('KATA_GRADLE', str(next((d / 'kata-lab' for d in REPO.parents if (d / 'kata-lab/gradle').is_dir()), REPO.parent / 'kata-lab')) + r'\gradle\gradle-8.12\bin\gradle.bat')) # (a checkout inside another finds it too)
@contextlib.contextmanager
def turn(most=2):
    d = pathlib.Path(tempfile.gettempdir()) / 'kata_build'; d.mkdir(exist_ok=True); f = None
    while f is None:
        for i in range(most):
            h = open(d / str(i), 'a+')
            try: h.seek(0); msvcrt.locking(h.fileno(), msvcrt.LK_NBLCK, 1); f = h; break
            except OSError: h.close()
        else: time.sleep(1)
    try: yield
    finally: f.seek(0); msvcrt.locking(f.fileno(), msvcrt.LK_UNLCK, 1); f.close()
def build(what, *more):
    r = subprocess.run([str(GRADLE), 'build', '--console=plain', '-q', *more], cwd=REPO / what, env=dict(os.environ, JAVA_HOME=os.environ.get('LAB_JDK', r'C:\Program Files\Java\jdk-21')), capture_output=True, text=True, errors='replace')
    out = [l for l in (r.stdout + r.stderr).splitlines() if 'error:' in l or 'FAILED' in l or l.strip().startswith(('^', 'symbol', 'location', 'required', 'found'))]
    print(what, 'builds' if r.returncode == 0 else 'DOES NOT BUILD'); print('\n'.join(out[:60]))
    if r.returncode: print((r.stdout + r.stderr)[-1500:] if not out else ''); sys.exit(1)
with turn():
    build('kata-core')
    if 'core' not in sys.argv: build('kata-mod', '-PkataCore=' + str(next(j for j in (REPO / 'kata-core/build/libs').glob('kata-core-*.jar') if 'sources' not in j.name)).replace('\\', '/'))
