python moves.py "$@" 2>&1 | grep rows_ | sed 's/.*runs.//' ; python results.py | cut -c1-95; python snaps.py | grep -v "  [0-9] deg\|  1[0-9] deg\|  2[0-9] deg"
