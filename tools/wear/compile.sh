#!/bin/bash
# compile.sh : does it compile? Both mods of the checkout this file's in, one checkout at a time (they take turns), nothing installed anywhere.
D="$(cd "$(dirname "$0")/../.." && pwd -W)"; G="C:/Users/dropU/kata-lab/gradle/gradle-8.12/bin/gradle.bat"; export JAVA_HOME="C:/Program Files/Java/jdk-21"
K="$(cygpath "$TEMP")/kata_compile.lock"; n=0; until mkdir "$K" 2>/dev/null; do sleep 2; n=$((n+2)); [ $n -gt 560 ] && { echo "still somebody else's turn: run it again"; exit 2; }; done; trap 'rmdir "$K"' EXIT
(cd "$D/kata-core" && "$G" build --console=plain -q 2>&1 | grep -v "^Note") ; J=$(ls -t "$D"/kata-core/build/libs/kata-core-*.jar 2>/dev/null | grep -v sources | head -1); [ -z "$J" ] && { echo "kata-core didn't build"; exit 1; }
(cd "$D/kata-mod" && "$G" compileJava --console=plain -q -PkataCore="$J" 2>&1 | grep -v "^Note" | head -60; exit ${PIPESTATUS[0]}) && echo COMPILES || { (cd "$D/kata-mod" && "$G" compileJava --console=plain -q -PkataCore="$J" 2>&1 | grep -v "^Note" | head -60; exit ${PIPESTATUS[0]}) && echo COMPILES; }
