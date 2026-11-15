> **2026-11-13 Spring MVC + MyBatis 전환 작업본 안내**  
> 웹 백엔드는 Spring Framework 7 / MyBatis로 변경했습니다. 새로운 STS/Tomcat 11 실행 기준은 [`web-backend/README.md`](web-backend/README.md), 설계 및 검증표는 [`docs/spring-mybatis/00_START_HERE.md`](docs/spring-mybatis/00_START_HERE.md)를 확인하세요. 최종 실행 결과와 증빙은 [제출 검증 기록](docs/spring-mybatis/10_FINAL_VERIFICATION.md)에 정리했습니다.

# 틈 TEUM — EnjoyTrip Database

출발지·여행 취향·귀가 시간을 바탕으로 국내 여행 일정을 추천하고, 회원별 취향과 일정을 MySQL에 저장하는 서비스다.

![메인 화면](docs/design-desktop.jpg)

[모바일 화면](docs/design-mobile.jpg) · [DB 구조와 ERD](docs/DATABASE.md) · [화면 구성](docs/DESIGN.md)

## 주요 기능

- 시도·시군구·콘텐츠 유형별 관광지 검색과 주변 관광지 조회
- 회원가입, 로그인·로그아웃, 회원정보 수정·탈퇴, 비밀번호 변경·재설정
- 회원별 여행 취향 설문 저장·수정
- 당일·1박2일 여행 조건과 취향을 반영하는 세 가지 추천 일정
- 여행 일정 저장·조회·수정·삭제와 회원별 접근 권한 검사
- Kakao 지도·이동 경로와 TourAPI 추가 상세 정보 연동

관광지 목록과 지역 정보는 제공받은 관광지 DB에서 조회한다. 상세 설명·운영 정보는 필요할 때 TourAPI로 보완한다. 확인하지 못한 운영시간이나 이동시간은 확인된 정보로 표시하지 않는다.

## 기술 구성

| 영역 | 구성 |
|---|---|
| 화면 | JSP, HTML, CSS, Vanilla JavaScript |
| 서버 | Java 21, Spring MVC 7, Jakarta Servlet 6.1, Tomcat 11 |
| DB | MyBatis 3.5, MySQL 8.x, InnoDB, utf8mb4 |
| 추천 | JavaScript 추천 로직, 선택적으로 Java Beam Search·2-opt 엔진 |
| 외부 서비스 | 한국관광공사 TourAPI, Kakao 지도·경로 |

```text
JSP / JavaScript → Spring MVC Controller → Service → MyBatis Repository / Mapper → MySQL
```

MyBatis Mapper XML이 SQL을 정의한다. Controller, Service, Repository가 각각 요청 처리, 업무 규칙, 데이터 접근을 담당한다.

## 실행

소스를 빌드하려면 Java 21과 Maven 3.9 이상을 사용한다. 포함된 `deploy/ROOT.war`를 직접 배포할 때는 [Tomcat 환경변수 설정](web-backend/README.md#sts-실행)과 MySQL 8 스키마 준비가 필요하다. 아래 실행 스크립트와 검증 도구에는 Node.js 22 이상 및 Python 3이 필요하다.

### 1. 환경 설정

새 환경에서 프로젝트 루트에 `.env.local`을 만들고 DB 계정과 필요한 API 키를 입력한다.

```powershell
if (-not (Test-Path .env.local)) { Copy-Item .env.example .env.local }
```

```dotenv
TEUM_DB_URL=jdbc:mysql://127.0.0.1:3306/ssafy_trip?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Seoul
TEUM_DB_USER=본인_DB_계정
TEUM_DB_PASSWORD=본인_DB_비밀번호
TEUM_HTTP_PORT=18080
```

`.env.local`은 Git에서 제외된다. 지도·경로에는 Kakao 키, 추가 관광지 상세 조회에는 TourAPI 키가 필요하다. DB 지역·관광지 조회와 회원·취향·일정 저장은 TourAPI 키 없이 사용할 수 있다.

### 2. DB 초기화

새 환경의 빈 DB에만 실행한다. 수업에서 제공받은 `SSAFY_TRIP_Dump.sql`을 별도로 준비한다. 원본 덤프와 개인 DB 데이터는 저장소에 포함하지 않는다.

```powershell
python -X utf8 scripts/setup-db.py --dump "C:/자료/SSAFY_TRIP_Dump.sql"
```

이미 초기화한 DB에서는 확인만 실행한다.

```powershell
npm run db:check
```

기존 테이블이 있으면 초기화를 중단하며 자동으로 덮어쓰지 않는다. [초기화·테이블·인덱스·외래 키 설명](docs/DATABASE.md)을 참고한다.

### 3. Tomcat 실행

설치된 Tomcat 경로를 지정한다.

```powershell
npm run dev:tomcat -- "C:/ssafy/apache-tomcat-11.0.27"
```

접속: **http://127.0.0.1:18080/teum/index.html**

실행 폴더는 `web-backend/target/tomcat-local`이며 설치된 Tomcat의 설정이나 다른 애플리케이션을 변경하지 않는다. Java 추천 엔진은 별도 터미널에서 `npm run java:server`로 실행할 수 있다.

`npm run dev`는 Node 기반 브라우저 데모다. MySQL 연동을 검토할 때는 위 Tomcat 실행을 사용한다.

## DB 구성

| 구분 | 테이블 |
|---|---|
| 관광지 기준 정보 | `sidos`, `guguns`, `contenttypes`, `attractions` |
| 회원 | `users`, `password_reset_tokens` |
| 여행 취향 | `user_preferences`, `user_preference_categories` |
| 여행 일정 | `trips`, `trip_stops` |

- 시도·시군구는 복합 키로 연결하고, 관광지 외부 ID는 `content_id`로 관리한다.
- 비밀번호 원문 대신 PBKDF2 해시를 저장한다. 로그인은 서버 세션을 사용한다.
- 일정 소유자는 서버 세션에서 결정한다. 다른 회원의 일정은 조회·수정·삭제할 수 없다.
- 일정 스냅샷과 방문 장소를 하나의 트랜잭션으로 저장한다.
- 회원 삭제 시 관련 취향·일정·토큰을 연쇄 삭제한다.

DDL: [schema.sql](web-backend/src/main/resources/db/schema.sql) · 관계와 요청 흐름: [DATABASE.md](docs/DATABASE.md)

## 검증

```powershell
npm run check
npm run test:db-adapter
.\scripts\test-db.ps1
python -X utf8 scripts/verify-media.py
```

실제 Tomcat HTTP·재시작 검증은 별도 포트에서 수행한다.

```powershell
python -X utf8 web-backend/qa/live-db-flow.py --tomcat-home "C:/ssafy/apache-tomcat-11.0.27" --port 18081
```

2026-11-06 확인 결과:

- MySQL 8.0.46: 관광지 50,915건, 테이블 10개, 잘못된 시도·시군구 연결 0건
- JDBC 통합 테스트 34개, Java 서비스 테스트 27개, Tomcat HTTP 스모크 16개 통과
- 기존 JavaScript 회귀 테스트와 DB 프런트 어댑터 테스트 통과
- Tomcat 재시작 후 회원·취향·저장 일정 유지 확인
- 주요 화면 1440·768·390px 검사 실패 0개, 브라우저 로그인·취향 복원 확인

외부 지도·실시간 경로·TourAPI 보완 성공과 비밀번호 재설정 메일 발송은 위 DB 검증 결과에 포함하지 않는다. 재설정 메일에는 Resend 발송 설정이 별도로 필요하다. 관광지 초기 데이터의 자동 갱신은 구현하지 않았다.

## 디렉터리

| 경로 | 역할 |
|---|---|
| `web-backend/src/main/java/` | Controller, Service, Repository, 모델·보안 |
| `web-backend/src/main/webapp/WEB-INF/views/` | 실제 Tomcat JSP 화면 |
| `web-backend/src/main/resources/db/` | DB 스키마 |
| `js/`, `css/`, `assets/` | 화면과 WAR가 공유하는 자산 |
| `algorithm-java/` | Java 추천 엔진 |
| `scripts/` | 실행·DB 초기화·검증 도구 |
| `tests/`, `web-backend/src/test/`, `web-backend/qa/` | 회귀·JDBC·HTTP 테스트 |

이미지 출처는 [사진 출처](assets/images/photos/credits.htm), 글꼴 라이선스는 [OFL.txt](assets/vendor/fonts/OFL.txt)에 명시했다.

### Spring/MyBatis 전환 3차 검증 (2026-11-13)

오프라인 Controller·Mapper·JSP 정적 자산 검증을 확대했고, `web-backend/qa/run-live-docker.sh` 및 `.github/workflows/spring-mybatis-verification.yml`에 **테스트 전용 MySQL + Tomcat을 이용한 실제 통합 검증 자동화**를 추가했습니다. 3차 오프라인 결과는 [3차 검증 기록](docs/spring-mybatis/09_THIRD_PASS_VERIFICATION.md)에 남겼습니다. 최종 Maven 빌드와 Tomcat·MySQL 실행 결과는 [제출 검증 기록](docs/spring-mybatis/10_FINAL_VERIFICATION.md)에서 확인할 수 있습니다.
