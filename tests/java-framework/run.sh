#!/bin/bash
# SPDX-License-Identifier: GPL-2.0-or-later
#
# Tests for Husk's Java framework (src/java-framework), run on a desktop JVM:
# the framework is plain Java, so layout, input and the other logic apps lean
# on can be checked here without a phone. Needs a JDK 11 or later; HUSK_JDK
# picks one, else java and javac from PATH.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
FW="$HERE/../../src/java-framework"
BIN="${HUSK_JDK:+$HUSK_JDK/bin/}"
OUT="${OUT:-$(mktemp -d)}"
SEP=:; case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=';';; esac

"${BIN}javac" -nowarn --release 8 -encoding UTF-8 -d "$OUT/stubs" $(find "$FW/stubs" -name '*.java')
(cd "$FW" && find src gen-src -name "*.java") > "$OUT/framework.txt"
(cd "$FW" && "${BIN}javac" -nowarn --release 8 -encoding UTF-8 -Xmaxerrs 50 -cp "$OUT/stubs" -d "$OUT/framework" @"$OUT/framework.txt") 2>&1 | grep -v '^Note:' || true
[ -d "$OUT/framework/android" ] || { echo "the framework did not compile" >&2; exit 1; }

CP="$OUT/framework$SEP$OUT/stubs"
"${BIN}javac" -encoding UTF-8 -cp "$CP" -d "$OUT/tests" $(find "$HERE/src" -name '*.java')
TESTS=$(cd "$HERE/src" && find . -name '*Test.java' | sed 's#^\./##; s#\.java$##; s#/#.#g' | sort)
"${BIN}java" -cp "$OUT/tests$SEP$CP" husktest.Runner $TESTS
