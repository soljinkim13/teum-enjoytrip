# Spring/MyBatis 2차 검증 및 실행 인수인계

**기준일:** 2026-11-13  
**검증한 프로젝트:** `EnjoyTrip_DataBase-master/web-backend`  
**상태:** 오프라인 검증 완료 / 실제 WAR 및 MySQL 통합 테스트 미완료

## 1. 핵심 변경점

| 대상 | 변경 | 목적 |
|---|---|---|
| `mapper/UserMapper.java` | 회원 INSERT·UPDATE 파라미터를 `User` record에서 `Map<String,Object>`로 변경 | MyBatis가 Java record의 비표준 getter를 리플렉션하는 방식에 대한 런타임 의존성을 제거 |
| `repository/mybatis/MyBatisUserRepository.java` | `User`의 각 필드 명시적 바인딩 | 컬럼 이름과 매퍼 표현식의 일치, 비밀번호 해시·시각 누락 방지 |
| `src/test/java/com/teum/MyBatisAdapterSelfTest.java` | 새 테스트 추가 | 5종 실구현 Repository의 객체 변환과 Mapper 메서드 호출 검증 |
| `qa/test-mybatis-adapters.sh` | Maven 없이 `javac` 21로 새 Repository 컴파일·검증 | 실제 스프링 JAR가 없는 환경에서도 Repository 자체 로직 검사 |
| `qa/run-offline-verification.sh` | 한 번에 전체 오프라인 테스트 실행 | 기존 기능 회귀 확인 자동화 |
| `web-backend/README.md`, `04_TEST_AND_HANDOFF.md` | STS 환경변수 설정 명확화 | `.env.local` 파일만 생성했을 때 Spring이 기동 실패하는 문제 예방 |

## 2. 실제 실행한 검증

| 명령 | 결과 | 검증 범위 |
|---|---|---|
| `bash web-backend/test-core.sh` | PASS (27) | 기존 Service 로직 |
| `bash web-backend/qa/offline-http-test.sh` | PASS (27) | **기존** ApiServlet HTTP 계약 |
| `bash web-backend/qa/test-mybatis-adapters.sh` | PASS (38) | **새** MyBatis Repository Java 동작, 가짜 Mapper 활용 |
| `python3 web-backend/qa/check-spring-mybatis-static.py` | PASS (67) | Mapper XML/인터페이스 구성 및 정적 구조 |
| `node tests/backend-adapter.test.mjs` | PASS | 프런트 Servlet API 어댑터 |
| `node tests/database-adapter.test.mjs` | PASS | 프런트 DB 경로/오류 처리 |
| `npm test` | PASS | 기존 JS 기능·추천·여행 코스 |
| `bash algorithm-java/test.sh` | PASS | 기존 추천 알고리즘 |

> 이 결과는 실제 Spring Bean 생성, MyBatis SQL 실행, `@Transactional` 프록시의 동작을 증명하지 않습니다. 특히 38개 어댑터 검증은 테스트용 Mapper 구현체를 사용합니다.

## 3. 이 환경에서 진행할 수 없었던 검증

- `mvn clean package`: **Maven 바이너리 미설치**, Maven Central DNS 연결 실패 → 빌드가 실패했다고 판정하는 것이 아니라 **실행 불가**.
- MySQL 통합 테스트: MySQL 클라이언트/서버 및 접속 가능한 테스트 DB가 없음 → SQL 실행 미검증.
- Tomcat 실제 WAR 실행: Tomcat 미설치 및 WAR 없음 → HTTP/JSP 실제 렌더링 미검증.
- 외부 지도·TourAPI·메일: 서비스 자격증명/접속 환경 미제공.

## 4. STS/Windows에서 진행할 검증 순서

1. JDK 21, Maven 3.9+, Tomcat 11, MySQL 8 확인.
2. 원본 관광지 데이터 덤프가 없으면 `scripts/setup-db.py --dump <로컬덤프경로>`에 지정하거나 보유한 기존 실습 DB에 연결. **기존 DB를 초기화하지 마세요.**
3. `.env.example`을 `.env.local`로 복사하고 테스트용 DB 계정 설정.
4. **주의:** Spring `SpringConfig`는 `.env.local`을 직접 읽지 않습니다. STS `Run Configurations → Tomcat → Environment`에 `TEUM_DB_URL`, `TEUM_DB_USER`, `TEUM_DB_PASSWORD`를 지정하거나, 프로젝트 루트에서 `scripts/run-tomcat.ps1 -TomcatHome 'C:\path\to\apache-tomcat-11'` 실행(스크립트가 `.env.local`을 읽음).
5. STS에서 Existing Maven Projects로 `web-backend`를 임포트하고 Maven Update 수행.
6. 프로젝트 루트에서 `mvn -f web-backend/pom.xml clean package` 실행. `web-backend/target/ROOT.war` 생성 확인.
7. Tomcat에 `ROOT.war` 또는 `teum.war` 배포. `/api/auth/session`과 `/index.html` 200 응답 확인.
8. **별도의 테스트 DB에서만** `python web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080/teum` 실행. 해당 스크립트는 테스트 계정과 일정을 생성·삭제합니다.
9. 관광지 검색 → 회원가입 → 로그인 → 여행 일정 저장/조회/수정/삭제 → 타 계정 접근 차단 → 로그아웃 → 서버 재시작 후 DB 영속성 순으로 확인.
10. 실제 실행 로그와 화면 캡처를 README/UML/요구사항 추적표와 함께 최종 제출물에 반영.

## 5. 제출 시 판정

- **정적 구조 및 Java 도메인/어댑터 회귀:** 통과.
- **F101~F103, F107~F108 실제 Spring/MyBatis 완전 구현 판정:** **보류**. 데이터와 실행 서버에서의 기능 검증이 남아 있음.
- **F104 계획 저장·트랜잭션 롤백:** **보류**. 실제 SQL 다중 작업/롤백을 테스트 DB에서 검증해야 함.
- **F108 비밀번호 재설정 메일:** 키/발신 도메인 설정 및 실제 발송 시험 필요.
