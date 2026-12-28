#!/bin/sh
# The lab up again on what's built: server, then both clients (from tools/lab).
(KATA_TOWN=1 nohup python lab.py server > $HOME/kata-lab/server/out.log 2>&1 &)
sleep 13
KATA_TOWN=1 python -c "import subprocess,sys; d=subprocess.DEVNULL; subprocess.Popen([sys.executable,'restart.py'],creationflags=0x8,stdout=d,stderr=d,stdin=d)"
sleep 3; timeout 45 python restart.py wait; sleep 4
