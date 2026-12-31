"""Tells a lab client's Replay Mod what to do (see Replays.order), started with LAB_REPLAY=watch.  python replay.py [LabA] <order...>"""
import sys, time
import lab
def order(o, name='LabA', wait=6):
    d = lab.LAB / name / 'kata_trace'; d.mkdir(exist_ok=True); r = d / 'command.reply'; r.unlink(missing_ok=True); (d / 'command').write_text('replay ' + o)
    t = time.time()
    while time.time() - t < wait:
        if r.exists() and (s := r.read_text(encoding='utf8')): return s
        time.sleep(.05)
    return 'no answer'
if __name__ == '__main__': print(order(' '.join(sys.argv[1:])))
