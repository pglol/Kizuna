"""A sheet of stills, lettered, two across:  python sheet.py out.png "x y z yaw pitch" "x y z yaw pitch" ..."""
import sys, time, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); out, *at = sys.argv[1:]; got = []
lab.say('gamemode spectator LabA')
for i, a in enumerate(at):
    lab.say('execute in kata_core:town run tp LabA ' + a); time.sleep(3.5 if i else 6); im = cv2.resize(still.grab(h), (900, 506)); cv2.putText(im, 'abcdefghijkl'[i], (12, 44), 0, 1.3, (0, 0, 255), 3); got.append(im)
if len(got) % 2: got.append(np.zeros_like(got[0]))
cv2.imwrite(out, np.vstack([np.hstack(got[i:i + 2]) for i in range(0, len(got), 2)]))
