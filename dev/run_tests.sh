#!/usr/bin/env bash
# All offline tests of Underhold. Needs: bash, python3 (+ PyYAML), Java 21 (a JDK, or a JRE
# with the jdk.compiler module: dev/JavaRun.java is used when there is no javac). Logs: dev/.logs/
set -euo pipefail
cd "$(dirname "$0")/.."
PKG=package/underhold
CORE=$PKG/src/main/java/io/github/antikytheramech/underhold/core
LOG=dev/.logs
rm -rf "$LOG"; mkdir -p "$LOG"

javac_() {
  if command -v javac >/dev/null 2>&1; then javac "$@"; else java dev/JavaRun.java "$@"; fi
}

echo "== 1/3 scanner tests"
python3 "$PKG/tools/test_scan_structures.py"

echo "== 2/3 core tests (Java)"
javac_ -d "$LOG/core" $(find "$CORE" -name '*.java') "$PKG/src/test/java/io/github/antikytheramech/underhold/core/CoreTest.java"
java -cp "$LOG/core" io.github.antikytheramech.underhold.core.CoreTest "$PKG/src/main/resources/config.yml"

echo "== 3/3 plugin compile against API stubs (not the real Paper API; see dev/stubs/README.md)"
javac_ -d "$LOG/stubs" $(find dev/stubs -name '*.java')
javac_ -Xlint:all,-deprecation,-options -Werror -cp "$LOG/stubs" -d "$LOG/plugin" $(find "$PKG/src/main/java" -name '*.java')
echo "stub compile OK"

echo "ALL TESTS PASS"
