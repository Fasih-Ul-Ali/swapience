#!/usr/bin/env bash
# ---------------------------------------------------------------------------
#  Swapience: starts the website on http://localhost:8080
#
#  Run with ./run.sh. Java 17 or newer is the only requirement; the program has
#  no third party dependency, so Maven and an internet connection are not
#  needed to run it.
# ---------------------------------------------------------------------------
set -euo pipefail
cd "$(dirname "$0")"

if ! command -v java >/dev/null 2>&1; then
  echo "Java was not found. Install Java 17 or newer, then run this again."
  exit 1
fi

if [ -f target/swapience-1.0.0.jar ]; then
  echo "Starting Swapience. Open http://localhost:8080 in your browser."
  exec java -jar target/swapience-1.0.0.jar "$@"
fi

echo "Building Swapience. This happens once and takes about half a minute."
mkdir -p build/classes
find src/main/java -name '*.java' > build/sources.txt
javac -d build/classes @build/sources.txt
cp -r src/main/resources/. build/classes/

echo "Starting Swapience. Open http://localhost:8080 in your browser."
exec java -cp build/classes com.swapience.WebMain "$@"
