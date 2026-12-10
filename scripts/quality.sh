#!/usr/bin/env bash
#
# Runs every quality gate and prints one line per tool.
#
# The usual way to run these is "mvn verify", which is what the pipeline in
# .github/workflows/build.yml does. This script exists so that the same four tools can be
# run against a machine that has the tool jars downloaded but no access to Maven Central,
# which is the situation on the university lab machines behind the proxy.
#
# Usage:  TOOLS=/path/to/tools ./scripts/quality.sh
#
set -euo pipefail

TOOLS="${TOOLS:-$HOME/tools}"
OUT="${OUT:-target/quality}"
CLASSES="${CLASSES:-target/classes}"

mkdir -p "$OUT"

if [ ! -d "$CLASSES" ]; then
  echo "Compiling into $CLASSES first."
  mkdir -p "$CLASSES"
  javac -d "$CLASSES" $(find src/main/java -name '*.java')
fi

echo "== Checkstyle =="
java -jar "$TOOLS/checkstyle-all.jar" -c config/checkstyle.xml \
     -f xml -o "$OUT/checkstyle.xml" $(find src -name '*.java') || true
echo "warnings: $(grep -c '<error' "$OUT/checkstyle.xml" || true)"

echo "== PMD =="
java -cp "$TOOLS/pmd/pmd-bin-7.8.0/lib/*" net.sourceforge.pmd.cli.PmdCli check \
     -d src/main/java -f xml -r "$OUT/pmd.xml" \
     -R category/java/bestpractices.xml,category/java/design.xml,category/java/errorprone.xml \
     --no-progress || true
echo "violations: $(grep -c '<violation' "$OUT/pmd.xml" || true)"

echo "== PMD copy and paste detector =="
java -cp "$TOOLS/pmd/pmd-bin-7.8.0/lib/*" net.sourceforge.pmd.cli.PmdCli cpd \
     -d src/main/java --minimum-tokens 60 -f xml > "$OUT/cpd.xml" || true
echo "duplicated blocks: $(grep -c '<duplication' "$OUT/cpd.xml" || true)"

echo "== SpotBugs =="
java -jar "$TOOLS/spotbugs/spotbugs-4.8.6/lib/spotbugs.jar" -textui -effort:max \
     -xml -output "$OUT/spotbugs.xml" "$CLASSES" || true
echo "bugs: $(grep -c '<BugInstance' "$OUT/spotbugs.xml" || true)"

echo
echo "Reports are in $OUT."
