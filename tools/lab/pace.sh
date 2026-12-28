# The speed through each leap in the last film (LabA): sh pace.sh <from> <to>
python tr.py $1 $2 | awk '{gsub(/[\[\],]/,""); d=sqrt(($2-px)^2+($4-pz)^2)/(($1-pt)*20+1e-9); if (d<3) printf "%s x%.1f y%.1f z%.1f moved%.2f %s %s\n",$1,$2,$3,$4,d,$8,$9; pt=$1;px=$2;pz=$4}' | awk '/VAULT/{f=9} f>0{if (n++%2==0) print; f--}'
