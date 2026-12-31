"""Builds the whole town in the lab, where nothing stands: python town.py [x z]"""
import sys, time, lab
x, z = map(int, sys.argv[1:3]) if len(sys.argv) > 2 else (2000, 2000); w = 'execute in kata_core:town run '
for a in range(x - 80, x + 470, 256):
    for b in range(z - 80, z + 560, 160): lab.say(w + f'forceload add {a} {b} {min(a + 255, x + 470)} {min(b + 159, z + 560)}')
time.sleep(2); lab.say(w + f'kata town {x} 64 {z}')
