#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
. ./scripts/environment.sh
sh scripts/build.sh
entry=edu.campus.ApiServer
if [ "${1:-}" = "--console" ]; then entry=edu.campus.ConsoleApp; fi
exec java -cp 'build/classes:lib/*' "$entry"
