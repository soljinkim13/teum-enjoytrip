#!/usr/bin/env bash
# Full isolated Spring/MyBatis integration verification on a Linux Docker host.
# No production database; all containers/network are disposable.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
for program in docker curl python3; do
  command -v "$program" >/dev/null || { echo "MISSING: $program" >&2; exit 2; }
done

SUFFIX="${GITHUB_RUN_ID:-local}-$$"
NETWORK="teum-qa-${SUFFIX}"
DB="teum-qa-db-${SUFFIX}"
WEB="teum-qa-web-${SUFFIX}"
DB_PASSWORD="teum-ci-disposable-only"
PORT="${TEUM_QA_PORT:-18080}"
cleanup() {
  result=$?
  if ((result != 0)); then
    echo "Integration failed; recent Tomcat log:" >&2
    docker logs "$WEB" --tail 100 2>&1 || true
  fi
  docker rm -f "$WEB" "$DB" >/dev/null 2>&1 || true
  docker network rm "$NETWORK" >/dev/null 2>&1 || true
}
trap cleanup EXIT

echo '[1/6] Compile and package full WAR in Maven 3.9 / JDK 21 container'
# Docker build uses Maven Central and needs network connectivity on the Docker host.
docker run --rm -v "$ROOT:/workspace" -w /workspace \
  maven:3.9-eclipse-temurin-21 mvn -B -ntp -f web-backend/pom.xml clean package
test -s web-backend/target/ROOT.war
python3 web-backend/qa/check-web-packaging.py

echo '[2/6] Create isolated MySQL network and schema'
docker network create "$NETWORK" >/dev/null
docker run -d --name "$DB" --network "$NETWORK" --network-alias mysql \
  -e MYSQL_ROOT_PASSWORD="$DB_PASSWORD" -e MYSQL_DATABASE=teum_ci \
  mysql:8.4 >/dev/null
ready=0
for i in $(seq 1 90); do
  if docker exec "$DB" mysqladmin ping -h127.0.0.1 -uroot -p"$DB_PASSWORD" \
      --silent >/dev/null 2>&1; then ready=1; break; fi
  sleep 2
done
if ((ready != 1)); then echo 'MySQL did not become healthy' >&2; exit 1; fi

echo '[3/6] Initialize dedicated test schema and eight synthetic tourism categories'
docker exec -i "$DB" mysql -uroot -p"$DB_PASSWORD" teum_ci \
  < web-backend/src/main/resources/db/schema.sql
docker exec -i "$DB" mysql -uroot -p"$DB_PASSWORD" teum_ci \
  < web-backend/qa/fixtures/test-fixture.sql

echo '[4/6] Start Tomcat 11 and deploy compiled WAR'
docker run -d --name "$WEB" --network "$NETWORK" -p "127.0.0.1:${PORT}:8080" \
  -v "$ROOT/web-backend/target/ROOT.war:/usr/local/tomcat/webapps/ROOT.war:ro" \
  -e 'TEUM_DB_URL=jdbc:mysql://mysql:3306/teum_ci?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC' \
  -e TEUM_DB_USER=root -e TEUM_DB_PASSWORD="$DB_PASSWORD" \
  tomcat:11.0-jdk25-temurin >/dev/null
ready=0
for i in $(seq 1 90); do
  if curl --max-time 3 -fsS "http://127.0.0.1:${PORT}/api/auth/session" >/dev/null 2>&1; then
    ready=1; break
  fi
  sleep 2
done
if ((ready != 1)); then echo 'Tomcat Spring Dispatcher did not become healthy' >&2; exit 1; fi

echo '[5/6] Exercise real HTTP/JSP/MyBatis, with isolated tourism test data'
python3 web-backend/qa/tomcat-smoke.py \
  --base-url "http://127.0.0.1:${PORT}" --expect-fixtures

echo '[6/6] Live integration PASS. Stopping disposable containers.'
