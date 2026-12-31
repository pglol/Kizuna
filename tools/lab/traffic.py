"""Puts the traffic's drivers through thousands of made-up streets, no game needed:  python tools/lab/traffic.py [how many] [seed]
Says how many people they touched, how often they stopped for nothing and how smoothly they drive (TrafficProof.java says how it's judged)."""
import os, pathlib, subprocess, sys, tempfile
REPO = pathlib.Path(__file__).resolve().parents[2]; BIN = pathlib.Path(os.environ.get('LAB_JDK', r'C:\Program Files\Java\jdk-21')) / 'bin'
SRC = REPO / 'kata-mod/src/main/java/net/pglol/katamod'
with tempfile.TemporaryDirectory() as d:
    subprocess.run([str(BIN / 'javac'), '-encoding', 'UTF-8', '-d', d, str(SRC / 'TrafficMind.java'), str(pathlib.Path(__file__).with_name('TrafficProof.java'))], check=True)
    sys.exit(subprocess.run([str(BIN / 'java'), '-cp', d, 'net.pglol.katamod.TrafficProof', *sys.argv[1:]]).returncode)
