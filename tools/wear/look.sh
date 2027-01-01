#!/bin/bash
# look.sh OUT.png WHAT...   pictures of hair and clothes, without the game (what can be asked for: the top of Preview.java)
D="$(cd "$(dirname "$0")/../.." && pwd -W 2>/dev/null || pwd)"; J="${LAB_JDK:-C:/Program Files/Java/jdk-21}/bin"
O="${TMPDIR:-/tmp}/wear_$(echo "$D" | cksum | cut -d' ' -f1)"; rm -rf "$O"; mkdir -p "$O"; OW="$(cygpath -m "$O" 2>/dev/null || echo "$O")"
"$J/javac" -nowarn -encoding UTF-8 -d "$OW" "$D"/kata-mod/src/main/java/net/pglol/katamod/wear/*.java "$D/tools/wear/Preview.java" && "$J/java" -Djava.awt.headless=true -Xmx1g -cp "$OW" Preview "$@"
