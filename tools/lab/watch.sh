# builds, starts LabA at its title with Replay Mod and opens a replay: bash watch.sh <replay file> [ms]
cd "$(dirname "$0")"; L=../../../kata-lab/LabA; [ -f $L/pid ] && taskkill //PID $(cat $L/pid) //F > /dev/null 2>&1; [ -z "$SKIP" ] && python build.py town 2>&1 | grep "error\|built" -A3 | head -20
(LAB_REPLAY=watch KATA_TOWN=1 python lab.py client LabA 60 > /dev/null 2>&1 &); for i in $(seq 60); do sleep 1; grep -q "Rendertype_entity_translucent_emissive\|rendertype_entity_translucent_emissive" $L/client.log && break; done; sleep 7
python replay.py open "$1"; for i in $(seq 30); do sleep 1; grep -q "Started 1* *[0-9]* worker threads\|Loaded entity tracker" $L/client.log && break; done; sleep 4; python replay.py speed 0; [ -n "$2" ] && python replay.py at $2
