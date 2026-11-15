#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
TMP="$(mktemp -d)";trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/classes"
find "$ROOT/src/main/java/com/teum" \( -path '*/controller' -o -path '*/config' -o -path '*/spring' -o -path '*/mapper' -o -path '*/repository/mybatis' \) -prune -o -name '*.java' -print > "$TMP/sources.txt"
javac -encoding UTF-8 -d "$TMP/classes" @"$TMP/sources.txt" "$ROOT/src/test/java/com/teum/BackendSelfTest.java"
java -cp "$TMP/classes" com.teum.BackendSelfTest
