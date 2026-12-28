"""Restarts the lab's two clients on the current build (the server keeps running), and stays until they close.

  python restart.py [fps]      (in the background; python restart.py wait: until both are in the world)"""
import os, signal, subprocess, sys, time
import lab
log, mark = lab.LAB / 'server' / 'logs' / 'latest.log', lab.LAB / 'restart.at'
if sys.argv[1:] == ['wait']:
    end = time.time() + 70
    while time.time() < end and (not mark.exists() or log.read_bytes()[int(mark.read_text()):].count(b'joined the game') < 2): time.sleep(0.5)
    time.sleep(3); raise SystemExit(print('both in' if time.time() < end + 3 else 'NOT in'))
lab.all_cores()
for n in ('LabA', 'LabB'):
    try: os.kill(int((lab.LAB / n / 'pid').read_text()), signal.SIGTERM)
    except (OSError, FileNotFoundError): pass
time.sleep(1.5)
mark.write_text(str(log.stat().st_size))
ps = [subprocess.Popen([sys.executable, 'lab.py', 'client', n, *(sys.argv[1:] or ['120'])]) for n in ('LabA', 'LabB')]
for p in ps: p.wait()
