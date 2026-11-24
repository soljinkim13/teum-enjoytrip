#!/usr/bin/env bash
# Regression suite that does not require Maven/Tomcat/MySQL.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
printf '\n[1/9] Existing backend service tests\n'; bash 01-backend/test-core.sh
printf '\n[2/9] Original Servlet contract tests\n'; bash 01-backend/qa/offline-http-test.sh
printf '\n[3/9] New MyBatis adapter tests (test stubs, NOT SQL)\n'; bash 01-backend/qa/test-mybatis-adapters.sh
printf '\n[4/9] Spring Controller methods (stubs, NOT Spring runtime)\n'; bash 01-backend/qa/verify-spring-controllers-offline.sh
printf '\n[5/9] Mapper/XML structural checks\n'; python3 01-backend/qa/check-spring-mybatis-static.py
printf '\n[6/9] JSP/CSS/JS and WAR resource layout\n'; python3 01-backend/qa/check-web-packaging.py
printf '\n[7/9] Browser backend adapter\n'; node 05-tests/backend-adapter.test.mjs
printf '\n[8/9] Browser DB adapter\n'; node 05-tests/database-adapter.test.mjs
printf '\n[9/9] Original frontend test suite\n'; npm test > /dev/null
printf '\nOFFLINE VERIFICATION PASS. Spring runtime, WAR packaging, MySQL queries and Tomcat HTTP remain UNTESTED.\n'
