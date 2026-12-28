#!/bin/sh
# A scene filmed, both halves laid out:  sh sw.sh <run> <scene> <from> <to>
timeout 75 python town.py $1 $2 2>&1 | grep -v png | cut -c1-400; R=$HOME/kata-lab/runs/$1
for h in A B; do python frames.py $1 $h $3 $4 24 6 >/dev/null && cp $R/frames.png $R/k$h.png; done
