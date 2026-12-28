# Both screens over each other from a film: sh pair.sh <run> <count> <secs> <from>
R="$HOME/kata-lab/runs/$1"; for h in A B; do python strip.py $1 $h "$R/$h.png" $2 $3 $4 & done; wait
python -c "import cv2,sys,numpy as np; r=sys.argv[1]; cv2.imwrite(r+'/q.png', np.vstack([cv2.imread(r+'/A.png'), cv2.imread(r+'/B.png')]))" "$R"
