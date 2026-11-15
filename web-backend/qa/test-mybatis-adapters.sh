#!/usr/bin/env bash
# Compile real Mapper interfaces & MyBatis adapters against temporary annotation/error stubs.
# Does not download dependencies or execute MyBatis XML / Spring transactions / MySQL.
set -euo pipefail
DIR="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/stub/org/apache/ibatis/annotations" \
  "$TMP/stub/org/springframework/stereotype" \
  "$TMP/stub/org/springframework/transaction/annotation" \
  "$TMP/stub/org/springframework/dao" "$TMP/classes"
cat > "$TMP/stub/org/apache/ibatis/annotations/Mapper.java" <<'JAVA'
package org.apache.ibatis.annotations;
import java.lang.annotation.*;
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE)
public @interface Mapper {}
JAVA
cat > "$TMP/stub/org/apache/ibatis/annotations/Param.java" <<'JAVA'
package org.apache.ibatis.annotations;
import java.lang.annotation.*;
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.PARAMETER)
public @interface Param { String value(); }
JAVA
cat > "$TMP/stub/org/springframework/stereotype/Repository.java" <<'JAVA'
package org.springframework.stereotype;
import java.lang.annotation.*;
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE)
public @interface Repository {}
JAVA
cat > "$TMP/stub/org/springframework/transaction/annotation/Transactional.java" <<'JAVA'
package org.springframework.transaction.annotation;
import java.lang.annotation.*;
@Retention(RetentionPolicy.RUNTIME) @Target({ElementType.METHOD,ElementType.TYPE})
public @interface Transactional {}
JAVA
cat > "$TMP/stub/org/springframework/dao/DuplicateKeyException.java" <<'JAVA'
package org.springframework.dao;
public class DuplicateKeyException extends RuntimeException {
    public DuplicateKeyException(String message) {super(message);}
}
JAVA
find "$TMP/stub" -name '*.java' -print > "$TMP/sources.txt"
find "$DIR/src/main/java/com/teum/mapper" -name '*.java' -print >> "$TMP/sources.txt"
find "$DIR/src/main/java/com/teum/repository/mybatis" -name '*.java' -print >> "$TMP/sources.txt"
find "$DIR/src/main/java/com/teum/repository" -maxdepth 1 -name '*.java' -print >> "$TMP/sources.txt"
find "$DIR/src/main/java/com/teum/model" -name '*.java' -print >> "$TMP/sources.txt"
printf '%s\n' "$DIR/src/main/java/com/teum/util/Json.java" "$DIR/src/test/java/com/teum/MyBatisAdapterSelfTest.java" >> "$TMP/sources.txt"
javac --release 21 -encoding UTF-8 -d "$TMP/classes" @"$TMP/sources.txt"
java -cp "$TMP/classes" com.teum.MyBatisAdapterSelfTest
