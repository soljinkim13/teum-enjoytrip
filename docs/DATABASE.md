> **Spring MVC/MyBatis 전환 알림 (2026-11-13):** 아래 문서는 기존 Servlet/JDBC 실행 이력과 데이터베이스 참고 설명을 포함합니다. 새로운 구성 및 실행 기준은 [`spring-mybatis/00_START_HERE.md`](spring-mybatis/00_START_HERE.md)와 [`../web-backend/README.md`](../web-backend/README.md)를 우선합니다.

# MySQL 연동

2026-11-06 기준. Servlet/JSP 실행에서는 관광지·회원·여행 취향·저장 일정을 MySQL로 관리한다. Node 개발 서버는 기존 브라우저 데모를 유지한다.

## 실행

현재 PC에는 `127.0.0.1:3306`의 MySQL 8.0.46에 `ssafy_trip` DB와 초기 데이터가 생성되어 있다. **초기화 명령을 다시 실행할 필요가 없다.**

프로젝트 루트에서 실행한다.

```powershell
# 이미 생성된 DB 확인
python -X utf8 scripts/setup-db.py --check

# Tomcat 실행: DB 설정을 주입하고 프로젝트 내부에 격리하여 빌드·배포
npm run dev:tomcat -- "C:/ssafy/apache-tomcat-11.0.27"
```

실행 폴더는 `web-backend/target/tomcat-local`이며 설치된 Tomcat의 conf/webapps를 수정하지 않는다. 기본 포트는 18080이고 `TEUM_HTTP_PORT`로 바꿀 수 있다.

접속 주소: `http://127.0.0.1:18080/teum/index.html`.

Java 21이 필요하다. Maven이 PATH에 있으면 Maven으로 빌드한다. Maven이 없으면 `scripts/build-war.py`가 로컬 Maven 캐시의 Servlet API 6.0.0과 MySQL Connector/J 8.4.0을 사용해 WAR를 만든다. 다른 PC에서는 Maven으로 의존성을 먼저 받거나 해당 스크립트에 JAR 경로를 지정해야 한다.

Java 추천 서버는 `npm run java:server`로 별도 실행할 수 있다. 지도·이동 경로와 추가 관광지 상세 정보는 각 외부 API의 키·접속 상태에 영향을 받는다. DB 목록·지역 조회와 회원·취향·일정 저장은 TourAPI 키 없이 동작한다.

## 새 환경 초기화

`.env.example`을 `.env.local`로 복사한 뒤 계정 정보를 입력한다. 비밀번호와 API 키는 Git에 포함하지 않는다.

```dotenv
TEUM_STORAGE=jdbc
TEUM_DB_URL=jdbc:mysql://127.0.0.1:3306/ssafy_trip?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Seoul
TEUM_DB_USER=본인_DB_계정
TEUM_DB_PASSWORD=본인_DB_비밀번호
```

빈 DB에만 초기화한다. 기본 원본 경로가 없으면 `--dump`로 제공받은 파일 경로를 지정한다.

```powershell
python -X utf8 scripts/setup-db.py --dump "C:/자료/SSAFY_TRIP_Dump.sql" --dry-run
python -X utf8 scripts/setup-db.py --dump "C:/자료/SSAFY_TRIP_Dump.sql"
```

초기화 계정에는 DB·테이블 생성과 초기 데이터 입력 권한이 필요하다. 실행 계정에는 해당 DB의 SELECT/INSERT/UPDATE/DELETE 권한만 부여할 수 있다. `schema.sql`은 구조 정의이고 `setup-db.py`는 DB 생성·원본 적재·검증을 담당한다.

기존 테이블이 하나라도 있으면 초기화를 중단한다. DROP/TRUNCATE, 기존 DB 자동 덮어쓰기, 기존 `teum` DB나 브라우저 데이터 자동 이전은 수행하지 않는다. 이전 버전의 DB를 계속 쓰려면 별도 마이그레이션이 필요하다. MySQL DDL은 자동 커밋되므로 초기화 도중 실패하면 생성된 구조는 남을 수 있으며, 초기 데이터 입력은 하나의 트랜잭션으로 처리된다.

## 테이블

| 테이블 | 데이터 | 주요 관계·제약 |
|---|---|---|
| sidos | 17개 시도 | sido_code UNIQUE |
| guguns | 234개 시군구 | (sido_code, gugun_code) UNIQUE |
| contenttypes | 8개 관광 유형 | 39번 명칭은 음식점으로 보정 |
| attractions | 50,915개 관광지 | content_id UNIQUE, 시도+시군구 복합 FK |
| users | 회원·비밀번호 해시 | 이메일 UNIQUE, 기존 UUID 유지 |
| user_preferences | 회원별 일반 취향 | user_id PK/FK, 점수 0~1 CHECK |
| user_preference_categories | 회원별 카테고리 점수 9개 | (user_id, category_code) PK |
| trips | 입력 조건·추천 결과 JSON | 소유 회원 FK |
| trip_stops | 일차·방문 순서·장소 스냅샷 | 일정 FK, 관광지 FK는 선택 |
| password_reset_tokens | 토큰 해시·만료 시각 | 회원 FK |

회원 삭제 시 취향·카테고리 점수·일정·방문 장소·토큰이 연쇄 삭제된다. 관광지 삭제 시 저장한 일정의 관광지 FK만 NULL이 되고, 장소명·좌표·추천 결과는 유지된다. 시군구가 제공되지 않은 관광지의 NULL은 허용한다.

```mermaid
erDiagram
    sidos ||--o{ guguns : contains
    sidos o|--o{ attractions : region
    guguns o|--o{ attractions : district
    contenttypes o|--o{ attractions : type
    users ||--o| user_preferences : owns
    user_preferences ||--o{ user_preference_categories : weights
    users ||--o{ trips : saves
    trips ||--o{ trip_stops : contains
    attractions o|--o{ trip_stops : optional_reference
    users ||--o{ password_reset_tokens : receives
```

지역·유형 조회는 복합 인덱스와 페이지 크기 제한(최대 100)을 사용한다. 주변 검색은 위도 범위를 먼저 제한하고 구면 거리 계산으로 반경 안의 장소를 정렬한다. 키워드 검색은 PreparedStatement의 LOCATE를 사용한다. 날짜 문자열 컬럼은 기존 모델과의 호환을 위해 UTC ISO-8601 형식을 유지한다.

## 요청 흐름

`JSP/JavaScript → Servlet → Service → JDBC Repository → MySQL`.

| API | 용도 |
|---|---|
| GET /api/regions | 시도 |
| GET /api/regions/{sidoCode}/subregions | 해당 시도의 시군구 |
| GET /api/places | 지역·유형·키워드·주변·페이지 조회 |
| GET /api/places/{contentId} | DB 관광지 상세 |
| GET /api/users/me/preferences | 로그인 회원 취향, 없으면 preference:null |
| POST /api/users/me/preferences | 취향 전체 저장 |
| DELETE /api/users/me/preferences | 로그인 회원 취향 삭제 |

기존 회원·일정·비밀번호 API는 유지한다. 변경 요청에는 세션 CSRF 토큰이 필요하다. 소유자 ID는 요청 본문이 아닌 서버 세션에서 결정한다.

브라우저의 장소 ID는 DB 내부 `no`가 아닌 `content_id`와 대응한다. DB 목록 조회 오류를 외부 API 성공으로 대체하지 않는다. 관광지 상세의 추가 설명·운영 정보는 TourAPI로 보완하며 실패하면 DB 정보와 운영시간 미확인 상태를 유지한다. 운영 중이라고 추정하지 않는다. 초기 제공 데이터는 과거 시점의 스냅샷이며 자동 갱신은 구현하지 않았다.

취향은 페이지 진입과 로그인 후 서버에서 읽어 메모리에 올린다. 추천 점수 계산은 기존 동기 함수를 유지하고, 저장 성공 후에만 캐시 갱신과 페이지 이동을 수행한다. Servlet 모드에서는 브라우저에 회원 취향을 영구 저장하지 않는다. `memory` 모드는 회원·취향·일정 테스트용이며 관광지 DB API는 503을 반환한다.

## 검증

```powershell
npm test
npm run test:db-adapter
.\scripts\test-db.ps1
python -X utf8 scripts/build-war.py
python -X utf8 web-backend/qa/live-db-flow.py --tomcat-home "C:/ssafy/apache-tomcat-11.0.27" --port 18081
```

실제 MySQL 통합 테스트는 UUID 기반 전용 계정을 생성하고 정리한다. HTTP 검증은 프로젝트 `target/tomcat-db-qa`에 격리된 CATALINA_BASE를 만들고 127.0.0.1:18081에서 Tomcat을 실행·종료한다. 설치된 Tomcat의 conf/webapps는 변경하지 않는다.

2026-11-06 검증 결과:

- 실제 MySQL: 관광지 50,915건, 잘못된 시도·시군구 연결 0건, 테이블 10개.
- MySQL JDBC 통합 34개: 필터·반경·입력 검증·한글·회원·취향·소유권·스냅샷·롤백·토큰 일회성·삭제 연쇄.
- 기존 Java 서비스 27개와 기존 JavaScript 회귀 테스트, DB 프런트 어댑터 테스트 통과.
- Tomcat 11.0.27: 실제 API 요청과 JSP 10개 응답 확인. 프로세스 종료 후 재실행하여 회원·취향·일정 영속성 확인. 기존 HTTP 스모크 16개 통과.
- 브라우저: 서울/강남구 관광지·음식점 조회, 상세 화면, 회원가입, 취향 저장, 마이페이지 새로고침 후 복원 확인.
- 외부 지도·실시간 이동 경로·TourAPI 보완 성공·비밀번호 재설정 메일 발송은 이번 DB 검증 범위에서 확인하지 않았다. 메일 기능에는 기존 Resend 설정이 필요하다.

브라우저 검증 화면: [취향 복원 화면](database-mypage-verified.jpg).
