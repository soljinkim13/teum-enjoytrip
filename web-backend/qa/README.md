# v1.2 검증 도구

## 1. 의존성 없이 HTTP 검증

```bash
bash web-backend/qa/offline-http-test.sh
```

`ApiServlet`과 실제 Service/Repository 코드에 Java 내장 HTTP 서버로 요청을 전달하는 **테스트 전용 Jakarta Servlet 모사 환경**입니다. 회원가입/로그인, CSRF, 사용자별 일정 접근권한 및 CRUD의 HTTP 동작을 검증합니다. `qa/stubs`는 테스트 전용이며 WAR에 포함되지 않습니다. **실제 Jakarta Servlet/Tomcat 구현과 동일하다는 보장은 없습니다.**

## 2. 실제 Tomcat에서 HTTP 스모크 테스트

```bash
mvn -f web-backend/pom.xml clean package
# Tomcat에 target/ROOT.war 배포 후
python3 web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080
```

테스트 계정 2개와 일정을 생성하고 삭제합니다. 테스트용 데이터베이스에서 실행하는 것을 권장합니다. Tomcat 재시작 후 영속성을 확인할 때는 `TEUM_STORAGE=jdbc` 및 MySQL 스키마를 먼저 설정하고 수동으로 재로그인/재조회를 수행하세요. 메모리 모드는 재시작 후 데이터가 없어지는 것이 정상입니다.

## 3. 추가 자동 테스트

```bash
bash web-backend/test-core.sh
node tests/backend-adapter.test.mjs
node tests/server-session-lifecycle.test.mjs
npm test
bash algorithm-java/test.sh
```

## 검증 범위 및 제한

- 네트워크 연결이 차단된 환경에서는 외부 TourAPI/Kakao API/Resend 발송을 검증할 수 없습니다.
- Maven/Tomcat 및 MySQL이 없는 환경에서 생성한 리포트는 실제 WAR 배포 및 DB 영속성 테스트를 의미하지 않습니다.
- 웹페이지의 시각적 검수는 실제 배포 브라우저/기기에서 추가 확인하십시오.
