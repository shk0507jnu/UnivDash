#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
mkdir -p bin build/test-classes dist docs/api lib resources
find src/main/java -name '*.java' > build/sources.txt
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin @build/sources.txt
cp -R resources/. bin/
jar --create --file dist/UnivDash-0.4.3-beta.jar --main-class univdash.Main -C bin .
javadoc -quiet -encoding UTF-8 -charset UTF-8 -docencoding UTF-8 -Xdoclint:all,-missing -d docs/api -sourcepath src/main/java -subpackages univdash
if [ -d src/test/java ]; then
find src/test/java -name '*.java' > build/tests.txt
javac --release 17 -encoding UTF-8 -cp bin -d build/test-classes @build/tests.txt
java -ea -cp bin:build/test-classes univdash.BetaTests
fi
