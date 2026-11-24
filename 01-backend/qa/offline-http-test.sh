#!/usr/bin/env bash
# Offline HTTP scenario with a minimal, TEST-ONLY Jakarta Servlet facade.
# This checks ApiServlet HTTP behavior without claiming actual Tomcat compatibility.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/classes"
find "$ROOT/qa/stubs" -name '*.java' > "$TMP/sources"
find "$ROOT/src/main/java/com/teum" \( -path '*/spring' -o -path '*/mapper' -o -path '*/repository/mybatis' \) -prune -o -name '*.java' -print >> "$TMP/sources"
echo "$ROOT/qa/src/com/teum/controller/OfflineHttpTest.java" >> "$TMP/sources"
javac -encoding UTF-8 -d "$TMP/classes" @"$TMP/sources"
java --add-modules jdk.httpserver -cp "$TMP/classes" com.teum.controller.OfflineHttpTest
