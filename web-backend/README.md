# TEUM Web Backend — Spring MVC + MyBatis (2026-11-13)

**원본 EnjoyTrip/TEUM을 Spring Framework + MyBatis로 전환한 작업본입니다.** 기존 JSP/JavaScript/추천 엔진/DB 스키마를 보존했습니다.

> 실제 빌드·배포 결과와 실행 화면은 [제출 검증 기록](../docs/spring-mybatis/10_FINAL_VERIFICATION.md)을 참고하세요.

## 필수 환경
- **JDK 21**, **Maven 3.9+**, **Apache Tomcat 11** (Servlet 6.1).
- **Spring Framework 7.0.10**, **MyBatis-Spring 4.1.0**, MyBatis 3.5.19.
- **MySQL 8** + 기존 `src/main/resources/db/schema.sql`의 10개 테이블 및 관광지 데이터.
- `TEUM_DB_URL`, `TEUM_DB_USER`, `TEUM_DB_PASSWORD` 환경변수 필수.

## STS 실행
1. 프로젝트 루트의 `.env.example`을 `.env.local`로 복사하고 DB 접속정보 기입. 비밀키를 저장소에 올리지 마세요. **중요: `.env.local`은 Spring/Tomcat이 직접 읽지 않습니다.**
2. STS → Existing Maven Project → `web-backend/pom.xml` import, Maven Update.
3. JDK 21과 Tomcat 11 연결. STS의 Tomcat **Run Configuration → Environment**에서 `TEUM_DB_URL`, `TEUM_DB_USER`, `TEUM_DB_PASSWORD`를 실제 **프로세스 환경변수**로 지정합니다. `.env.local`만 저장하면 Spring 시작 시 `TEUM_DB_URL is required` 오류가 발생합니다. 대신 `scripts/run-tomcat.ps1 -TomcatHome <Tomcat설치경로>` 또는 `npm run dev:tomcat -- <Tomcat설치경로>`로 실행하면 스크립트가 `.env.local`을 읽어 프로세스 환경에 전달합니다.
4. `mvn -f web-backend/pom.xml clean package` → `target/ROOT.war` 배포.
5. 배포 이름이 `ROOT.war`이면 `http://localhost:8080/index.html`, `teum.war`이면 `http://localhost:8080/teum/index.html`.
6. DB가 준비되지 않았으면 Spring 컨텍스트가 시작되지 않도록 **의도적으로 fail-fast** 설정했습니다.

## 기존 로컬 도구
- `npm run dev:tomcat -- <TomcatHome>`: Maven 빌드 후 전용 로컬 포트(기본 18080)에 `teum.war` 배포.
- `scripts/run-tomcat.ps1`: Windows Tomcat 실행용. Maven을 설치해야 사용 가능.
- 기존 `scripts/build-war.py`는 Maven 호출 래퍼로 변경했습니다. 과거의 수동 `javac` 빌드는 중단했습니다.
- `bash web-backend/test-core.sh`: 순수 Java 기존 Service 테스트.
- `bash web-backend/qa/offline-http-test.sh`: **레거시 ApiServlet만** 검증. 새 Spring 컨트롤러 검증에 사용하지 마세요.
- `bash web-backend/qa/test-mybatis-adapters.sh`: 실제 MyBatis Repository/Mapper 인터페이스를 임시 스텁으로 컴파일하고 **어댑터 동작 38개 검증**. MyBatis SQL 엔진, Spring 트랜잭션, MySQL 연결을 실행한 것은 아닙니다.

## 설정
- DB: `TEUM_DB_URL=jdbc:mysql://127.0.0.1:3306/ssafy_trip?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Seoul`, `TEUM_DB_USER`, `TEUM_DB_PASSWORD`.
- 외부 연동 선택: `KAKAO_JS_KEY`, `KAKAO_REST_API_KEY`, `TOUR_API_KEY`, `RESEND_API_KEY`, `TEUM_FROM_EMAIL`, `TEUM_PUBLIC_BASE_URL`, `TEUM_JAVA_PORT`.
- `TEUM_STORAGE`는 이 Spring 런타임의 저장소 선택에 사용되지 않습니다. **항상 MyBatis/MySQL 기반**이며, `/api/runtime-config`의 `storageMode`는 `mybatis`입니다.
- 외부 호출용 Servlet(`ProxyServlet`, `KakaoServlet`, `AlgorithmServlet`)은 이번 단계에서 유지했습니다.

## 코드의 주요 진입점
- `com.teum.spring.config.WebAppInitializer` → `DispatcherServlet` `/` 등록.
- `com.teum.spring.config.SpringConfig` → DB, SqlSessionFactory, MapperScan, 트랜잭션, Service Beans.
- `com.teum.spring.controller` → Spring MVC REST/Page Controllers.
- `com.teum.repository.mybatis` → `@Repository` MyBatis 구현.
- `com.teum.mapper` / `src/main/resources/mapper` → 인터페이스 및 SQL XML.
- 순수 Java 서비스는 `com.teum.service`에 그대로 유지.

**상세 요구사항 추적표·API·클래스 다이어그램·테스트 계획:** [`../docs/spring-mybatis/00_START_HERE.md`](../docs/spring-mybatis/00_START_HERE.md).

## Spring MVC + MyBatis 3차 검증 (2026-11-13)

기존 Servlet/JDBC 테스트에 더해, 실제 Spring Controller Java 메서드와 MyBatis Repository의 오프라인 테스트를 추가했습니다.

```bash
# 현재 환경에서 Maven/DB 없이 실행 가능한 검사
bash web-backend/qa/run-offline-verification.sh

# Linux Docker 환경에서 빌드 + MySQL + Tomcat + 엔드투엔드 API 자동 검증
bash web-backend/qa/run-live-docker.sh
```

두 번째 명령은 Docker 이미지를 다운로드하고 **폐기 가능한 별도 MySQL DB**를 생성한 뒤 테스트·정리합니다. 운영 DB를 초기화하지 않습니다. GitHub Actions 설정은 `.github/workflows/spring-mybatis-verification.yml`에 있습니다. Docker 없이 실행한 동일 스택의 검증 결과는 [제출 검증 기록](../docs/spring-mybatis/10_FINAL_VERIFICATION.md)을 참고하세요.
