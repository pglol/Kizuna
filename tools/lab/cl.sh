#!/bin/sh
# Both clients again (the server stays up).
KATA_TOWN=1 python -c "import subprocess,sys; d=subprocess.DEVNULL; subprocess.Popen([sys.executable,'restart.py'],creationflags=0x8,stdout=d,stderr=d,stdin=d)"
sleep 3; timeout 45 python restart.py wait; sleep 4
