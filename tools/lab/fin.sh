#!/bin/sh
# Every finisher filmed and laid out, a row each:  sh fin.sh <run> <A|B>
timeout 100 python town.py $1 finish 2>&1 | grep looks | tee l.tmp; set -- $1 $2 $(sed 's/looks: //' l.tmp | awk '{for(i=2;i<=NF;i+=2)printf "%s ",$i}'); rm l.tmp
R=$1; H=$2; shift 2
python cut.py $R $H a.png 10 0.15 1.95 $1 $2 $3 $4 & python cut.py $R $H b.png 10 0.15 2.3 $5 $6 $7 $8 $9 & wait
