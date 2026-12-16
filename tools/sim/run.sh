#!/usr/bin/env bash
# Runs the game-logic simulations (pure Java, no Android needed). Requires tools/stubcheck/check.sh first.
#   Sim     – 3000 random games: invariants, termination, illegal sixes, end-game length
#   Pity    – guarantee-six rule
#   Pool    – length of the distribution phase for different pool six chances
#   Prob    – probability text formatting
#   LogDemo – prints a sample game log
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
CP="$HERE/../stubcheck/build/sout:$HERE/../stubcheck/build/out"
mkdir -p "$HERE/build"
javac -encoding UTF-8 -cp "$CP" -d "$HERE/build" "$HERE"/*.java
for c in ${@:-Sim Pity Pool}; do echo "== $c"; java -cp "$CP:$HERE/build" "$c"; done
