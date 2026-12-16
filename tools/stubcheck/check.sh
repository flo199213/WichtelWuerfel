#!/usr/bin/env bash
# Compile check without Android SDK: generates stub classes for all Android APIs the app uses
# (spec.txt) plus an R.java from the resources, then compiles the app sources against them.
# Catches typos, type errors and missing resources. Does NOT verify real Android API signatures:
# when new Android APIs are used, add them to spec.txt (with their real signatures).
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
SRC="$HERE/../../app/src/main/java/de/wichtelwuerfel/app"
cd "$HERE"
python3 gen_r.py
python3 gen.py
rm -rf build/sout build/out
javac -nowarn -encoding UTF-8 -d build/sout $(find build/stubs -name "*.java")
javac -encoding UTF-8 -Xlint:all,-cast,-serial,-this-escape -Xmaxerrs 500 -cp build/sout -d build/out build/gen/de/wichtelwuerfel/app/R.java "$SRC"/*.java
echo "OK: app sources compile against the stubs"
