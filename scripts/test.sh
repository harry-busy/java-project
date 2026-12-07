#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
sh scripts/build.sh
find backend/src/test/java -name '*.java' > build/test-sources.txt
javac --release 21 -encoding UTF-8 -cp build/classes -d build/classes @build/test-sources.txt
java -cp 'build/classes:lib/*' edu.campus.DomainTest
java -cp 'build/classes:lib/*' edu.campus.HttpTest
java -cp 'build/classes:lib/*' edu.campus.AuthTest
