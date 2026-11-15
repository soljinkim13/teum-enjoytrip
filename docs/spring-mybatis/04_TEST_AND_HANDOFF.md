# 04. 테스트 / 인수인계 / 실습 환경

## 이미 실제로 확인된 것 (이 작업 환경)

| 항목 | 명령 | 결과 | 의미 |
|---|---|---|---|
| 레거시 핵심 Service/Repository 테스트 | `bash web-backend/test-core.sh` | **PASS 27 assertions** | 기존 도메인 동작 유지(신규 Spring 구현은 제외) |
| 오프라인 기존 HTTP 시나리오 | `bash web-backend/qa/offline-http-test.sh` | **PASS 27 assertions** | 레거시 `ApiServlet` 테스트, 새 Controller의 실기동 아님 |
| 프런트엔드 어댑터 | `node tests/backend-adapter.test.mjs` | **PASS** | API 계약을 쓰는 브라우저 JS 검증 |
| DB 프런트 어댑터 | `node tests/database-adapter.test.mjs` | **PASS** | DB 라우트/오류 처리 JS 검증 |
| 세션 캐시 | `node tests/server-session-lifecycle.test.mjs` | **PASS** | JS 세션 캐시 흐름 |
| 통합 JS 테스트 | `npm test` | **PASS** | 기존 추천/취향/여행 코스 유지 |
| Java 추천 엔진 | `bash algorithm-java/test.sh` | **PASS** | 별도 Java 추천 서버의 핵심 알고리즘 |
| 신규 소스 문법 | 개발 환경의 임시 Spring/MyBatis 인터페이스로 `javac` 검사 | **PASS** | **실제 라이브러리 호환 컴파일 아님** |
| Mapper XML·인터페이스 정적 검사 | `python web-backend/qa/check-spring-mybatis-static.py` | **PASS 67 assertions** | **SQL/DB 실행의 정확성은 보증하지 않음** |
| **신규 MyBatis Repository 어댑터 오프라인 테스트** | `bash web-backend/qa/test-mybatis-adapters.sh` | **PASS 38 assertions** | 실제 어댑터의 데이터 변환·Mapper 호출·소유자 구분·경로 저장 검증. **Spring AOP/DB/실제 MyBatis는 제외** |

## 아직 수행되지 않은 작업 (필수)
- Maven 실제 의존성 해결 및 WAR 생성.
- Spring `DispatcherServlet`의 초기화 / Bean 생성 / MapperScan 동작.
- MySQL에 연결해 XML의 SQL 파싱 및 CRUD 실행.
- Tomcat 11 실기동, 화면 포워드, API 경로 충돌 검증.
- 실제 TourAPI/Kakao 호출과 메일 전송.
- DB 데이터 개수, 응답시간, 모바일 렌더링 검증.

## STS/Tomcat 11 인수 절차
1. **별도 작업용 MySQL DB**를 준비. `.env.example` 복사 → `.env.local` 생성 후 DB 계정과 JDBC URL 설정. **비밀번호 Git 커밋 금지**.
2. 데이터가 없는 실습 DB만 `scripts/setup-db.py`로 초기화. 기존 DB는 `--check`만 먼저 실행.
3. STS에서 `web-backend/pom.xml`을 **Existing Maven Project**로 임포트. **Maven Update** 수행. `src/main/resources/db/schema.sql`과 Mapper XML 파일 포함 여부 확인.
4. JDK 21과 **Tomcat 11(Servlet 6.1)** 지정. **STS Tomcat Run Configuration의 Environment에 `TEUM_DB_URL`, `TEUM_DB_USER`, `TEUM_DB_PASSWORD`를 추가**. `.env.local` 파일만 만들어서는 Java 환경변수로 자동 전달되지 않습니다. 또는 `scripts/run-tomcat.ps1`/`npm run dev:tomcat`으로 실행합니다. `mvn -f web-backend/pom.xml clean package` 실행.
5. `target/ROOT.war`를 `ROOT.war`로 배포하면 `/`, `teum.war`로 배포하면 `/teum/`.
6. `GET /api/auth/session`으로 CSRF 토큰 확보 후, 변경 요청에 `X-CSRF-Token` 전달.
7. SQL/회원/일정 기능 테스트 후 화면 캡처.

## 필수 기능 테스트 케이스

| TC | 요구 | 테스트 절차 | 기대 결과 |
|---|---|---|---|
| TC01 | F101 | GET `/api/regions` | 지역 `code/name` 목록 |
| TC02 | F101 | 지역 선택 후 시군구 목록 | 해당 시군구 필터 |
| TC03 | F102 | 12/32/39 유형을 지역별 조회 | 유형별 관광지 조회 |
| TC04 | F103 | 14/15/25/38 유형 조회 | 문화/축제/코스/쇼핑 결과 |
| TC05 | F101 | GET `/api/places/{contentId}` | 상세 필드와 source=`database` |
| TC06 | F101 | 잘못된 반경/위도/유형 | 400 JSON |
| TC07 | F107 | 이메일·비번·닉네임으로 가입 | 201, users DB 저장 |
| TC08 | F107 | 동일 이메일 재가입 | 409 DUPLICATE_EMAIL |
| TC09 | F108 | 로그인 전·후 session 비교 | authenticated 변경, 세션 ID 교체 |
| TC10 | F108 | CSRF 없이 POST 로그인 | 403 CSRF_REQUIRED |
| TC11 | F108 | 로그인 후 로그아웃 | 세션 무효화 |
| TC12 | F107 | 회원 정보 수정/비밀번호 변경 | DB 반영, 재로그인 확인 |
| TC13 | F107 | 현재 비밀번호 틀린 상태의 탈퇴 | 403, DB 그대로 |
| TC14 | F107 | 정상 탈퇴 | 계정·연관 일정 FK 삭제, 세션 무효화 |
| TC15 | F108 | 비밀번호 재설정 요청 | 등록 계정일 때 메일 발송(설정 필요) |
| TC16 | F108 | 만료·재사용된 재설정 토큰 | 400 및 재사용 불가 |
| TC17 | F104 | 사용자 A 일정 생성 및 재조회 | trips, trip_stops 저장 |
| TC18 | F104 | A의 일정 ID를 B로 조회 | 404/접근 불허 |
| TC19 | F104 | 일정 수정 과정 의도적 SQL 오류 | 전체 롤백, 기존 일정 유지 |
| TC20 | 기존 기능 | 취향 저장 후 재조회/삭제 | weights 정합성 확인 |
| TC21 | 환경 | 톰캣 재시작 후 조회 | DB 영속성 확인 |
| TC22 | 환경 | `GET /index.html`, `/api/runtime-config` | JSP 화면과 설정 응답 |

## 클래스 다이어그램 제출용 범위
- 컨트롤러: Page/Place/Auth/User/Trip/Runtime.
- 서비스: Place/User/Trip/Preference/PasswordReset, AccountService, PasswordResetFacade.
- 저장소: Repository 인터페이스 + MyBatis 구현체 + Mapper 인터페이스.
- 모델: User/Trip.
- 공통: SpringConfig, WebAppInitializer, ApiSupport, ApiErrorHandler.

## 상태 요약

[최종 검증 기록](10_FINAL_VERIFICATION.md)에서 Maven WAR 빌드, Tomcat·MySQL 통합 테스트, 실행 화면 및 외부 연동의 확인 범위를 확인할 수 있습니다.
