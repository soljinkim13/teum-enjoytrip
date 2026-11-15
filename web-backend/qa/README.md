> **2026-11-13 Spring/MyBatis 전환 안내:** 이 디렉터리의 오프라인 HTTP 테스트는 기존 `ApiServlet`을 직접 검사하므로 실제 Spring 컨트롤러를 검증하지 않습니다. 신규 정적 검사는 `python web-backend/qa/check-spring-mybatis-static.py`, 실제 통합 검증은 Tomcat 11 + Maven 빌드 후 `tomcat-smoke.py`로 수행하세요.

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

## 4. MyBatis Repository 어댑터 오프라인 테스트 (추가)

```bash
bash web-backend/qa/test-mybatis-adapters.sh
```

실제 `MyBatis*Repository` Java 클래스와 Mapper 인터페이스를 JDK 21로 컴파일합니다. Spring/MyBatis 어노테이션과 예외만 임시 테스트용 스텁으로 대체합니다. **38개 assertions**에서 회원 필드 바인딩, 중복 이메일 매핑, 여행 일정·경유지 저장, 사용자별 접근 제한, 취향 가중치 교체, 주변 검색의 페이징·위도 범위, 비밀번호 재설정 토큰의 1회성 동작을 확인합니다. **XML 쿼리 실행, 실제 DB, Spring @Transactional AOP는 검증하지 않습니다.**

## 3차: Spring Controller 검증 및 실제 Docker 통합 실행

- `bash web-backend/qa/run-offline-verification.sh` : 기존+신규 코드 오프라인 검사 9단계 (Maven 및 SQL을 실행하지 않음)
- `bash web-backend/qa/verify-spring-controllers-offline.sh` : 실제 Spring Controller Java 메서드를 테스트 스텁으로 컴파일·호출 (37 assertions)
- `python3 web-backend/qa/check-web-packaging.py` : JSP/정적 파일·POM 검사. `target/ROOT.war`가 있으면 실제 패키지 내용 검사
- `bash web-backend/qa/run-live-docker.sh` : **Linux + Docker + 인터넷** 환경에서 Maven, MySQL, Tomcat을 격리 실행해 실제 HTTP 검증
- `python3 web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080 --expect-fixtures` : 테스트 전용 SQL 픽스처가 적재된 경우에만 사용
- `.github/workflows/spring-mybatis-verification.yml` : 동일 검증을 GitHub Actions로 실행할 수 있는 워크플로

가짜 관광지 픽스처는 실습용 테스트 DB에만 사용합니다. 기존 관광공사 데이터는 이 픽스처로 대체하지 않습니다. 결과·한계는 `docs/spring-mybatis/09_THIRD_PASS_VERIFICATION.md` 참고.
