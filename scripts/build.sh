#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/classes lib
find backend/src/main/java -name '*.java' > build/sources.txt
javac --release 21 -encoding UTF-8 -d build/classes @build/sources.txt
if [ "${1:-}" = "--postgres" ]; then
  curl --fail --location https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.15/postgresql-42.7.15.jar --output lib/postgresql-42.7.15.jar
fi

