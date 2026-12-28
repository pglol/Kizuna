"""Films one style's own way of fighting: python styles.py <run> <style>   (restarts the clients in it)"""
import subprocess, sys, json, time, lab
run, st = sys.argv[1:3]
py = sys.executable
subprocess.run([py, 'deck.py', 'style', st], check=True)
subprocess.Popen([py, 'restart.py'], stdout=open(lab.LAB / 'restart.log', 'w'), stderr=subprocess.STDOUT, creationflags=0x8); time.sleep(3) # (it lives as long as they do)
subprocess.run([py, 'restart.py', 'wait'], check=True)
subprocess.run([py, 'session.py', run, *(sys.argv[3:] or ['style'])], check=True)
subprocess.run([py, 'results.py']); subprocess.run([py, 'snaps.py'])
import session
if sys.argv[3:]: raise SystemExit
t = dict(json.load(open(lab.LAB / 'runs' / run / 'marks.json'))['marks'])['style']
session.sheet(run, t + .6, t + 2.4, 8, 'B', 8, 240)
session.sheet(run, t + 2.5, t + 6.4, 56, 'B', 8, 240)
session.sheet(run, t + 6.4, t + 9.9, 56, 'B', 8, 240)
