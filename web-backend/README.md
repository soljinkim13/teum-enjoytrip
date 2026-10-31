> **Windows VS Code 통합 실행:** 프로젝트 루트 `docs/RUN_IN_VSCODE_v1.3.1.md`를 따르세요.
> `scripts/run-tomcat.ps1`은 `.env.local`의 환경변수를 현재 Tomcat 프로세스에 주입하고 `teum.war`를 배포합니다.

# TEUM Web(Backend) — Servlet / JSP MVC

원본 TEUM 알고리즘 및 HTML/CSS/JS 자산을 유지하면서 EnjoyTrip Java Track 명세의 **Web MVC + 회원/여행 저장 백엔드**를 추가한 프로젝트입니다.

## 요구 환경

- Java 21, Maven 3.9+, Tomcat **10.1 또는 11** (Jakarta Servlet 패키지)
- 선택: MySQL 8.0+ (JDBC 영속화 모드)
- 기존 추천 알고리즘: 별도 Java 서버(`../algorithm-java/run.sh`, 기본 포트 8787)
- 외부 API 접근/설정은 서버 환경변수로 주입; 프런트 코드에 REST 키를 삽입하지 않습니다.

> 개발 환경에서는 `TEUM_STORAGE=memory`가 기본입니다. 사용자·저장 일정은 서버를 재시작하면 삭제됩니다. **실서비스용 영속 저장이 아닙니다.**

## 실행

```bash
# 프로젝트 루트에서, Maven이 설치된 환경
mvn -f web-backend/pom.xml clean package
# 생성: web-backend/target/ROOT.war
# Tomcat의 webapps/ROOT.war로 복사 후 시작
# 브라우저: http://localhost:8080/
```

Tomcat에 이미 ROOT 애플리케이션이 있다면 중복 배포하지 마세요. STS에서는 `web-backend/pom.xml`을 Maven Project로 Import하고 Tomcat 10.1/11 서버에 배포할 수 있습니다. Tomcat 9는 `javax.servlet` 기반이므로 호환되지 않습니다.

Java 추천 고도화까지 사용하려면 프로젝트 루트에서 별도 터미널에 다음을 실행합니다.

```bash
bash algorithm-java/run.sh
```

Tomcat의 API 엔드포인트 `/api/algorithm/optimize`가 로컬 Java 알고리즘 서비스로 요청을 전달합니다. 서비스 미실행 시 기존 JS 추천 경로가 fallback으로 동작하도록 기존 로직을 보존했습니다. 실제 외부 API 없이 테스트할 때는 기존의 mock/fixture 기반 테스트를 사용하세요.

## 환경 변수

| 변수 | 기본값 | 기능 |
|---|---|---|
| `TEUM_STORAGE` | `memory` | `memory` 또는 `jdbc` |
| `TEUM_DB_URL` | 없음 | `jdbc:mysql://localhost:3306/teum?useUnicode=true&characterEncoding=utf8` |
| `TEUM_DB_USER` | 없음 | DB 계정 |
| `TEUM_DB_PASSWORD` | 없음 | DB 비밀번호 |
| `TOUR_API_KEY` | 없음 | 공공데이터포털 한국관광공사 API 서비스키(Decoding Key) |
| `KAKAO_REST_API_KEY` | 없음 | Kakao REST API (서버 전용) |
| `KAKAO_JS_KEY` | 없음 | Kakao JavaScript 지도 키(공개 가능한 키, 등록 도메인 필수) |
| `TEUM_JAVA_PORT` | 8787 | 추천 알고리즘 로컬 서비스 포트 |
| `RESEND_API_KEY` | 없음 | 이메일 전송용 API 키 (비밀번호 찾기 사용 시) |
| `TEUM_FROM_EMAIL` | 없음 | 인증된 발신자 주소 (예: `support@example.com`) |
| `TEUM_PUBLIC_BASE_URL` | 없음 | HTTPS 공개 서비스 주소, 재설정 링크 생성용 |

Tomcat의 `setenv.sh`, STS 서버 실행 구성 또는 IDE 환경변수에 설정하십시오. 실제 비밀키가 포함된 파일은 Git에 포함하지 않습니다.

### MySQL로 영속화하기

1. `CREATE DATABASE teum CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`
2. `web-backend/src/main/resources/db/schema.sql`을 해당 DB에 실행합니다.
3. `TEUM_STORAGE=jdbc`, `TEUM_DB_URL`, `TEUM_DB_USER`, `TEUM_DB_PASSWORD`를 설정합니다.
4. Tomcat을 재시작한 뒤 가입, 로그인, 일정 저장, 서버 재시작 후 재조회를 확인합니다.

운영환경의 스키마 변경은 Flyway 등의 마이그레이션 툴 도입을 권장합니다. `memory` 데이터를 자동으로 JDBC로 이전하는 기능은 아직 구현하지 않았습니다.

## Web MVC 책임

- **View:** `src/main/webapp/WEB-INF/views/*.jsp` (기존 UI를 JSP로 배치, 컨텍스트 경로 처리)
- **Controller:** `PageServlet`, `ApiServlet`, `ProxyServlet`, `KakaoServlet`, `AlgorithmServlet`, `RuntimeServlet`
- **Service:** `UserService`, `TripService` (검증/권한/업무 규칙)
- **Repository:** `UserRepository`, `TripRepository` 인터페이스 + Memory/JDBC 구현
- **Model:** `User`, `Trip`; 관계형 테이블은 `users`, `trips`, `trip_stops`

## API 목록

| 메서드 | 엔드포인트 | 인증 |
|---|---|---|
| GET | `/api/auth/session` | 선택 (CSRF 토큰 발급) |
| POST | `/api/auth/register` | 선택 |
| POST | `/api/auth/login` | 선택 |
| POST | `/api/auth/logout` | 세션 권장 |
| POST | `/api/auth/password-reset/request` | 선택·메일 발송 설정 필요 |
| POST | `/api/auth/password-reset/confirm` | 선택·20분 일회성 토큰 |
| GET/PATCH/DELETE | `/api/users/me` | 필수 |
| PATCH | `/api/users/me/password` | 필수, 현재 비밀번호 |
| GET/POST | `/api/trips` | 필수 |
| GET/PATCH/DELETE | `/api/trips/{id}` | 필수 + 본인 소유권 검사 |
| GET | `/api/external/tour/{endpoint}` | 불필요 (서버 키 필요) |
| GET | `/api/runtime-config` | 불필요 |
| GET | `/api/kakao/{route}` | 불필요 (서버 키 필요) |
| GET/POST | `/api/algorithm/health`, `/api/algorithm/optimize` | 불필요 (로컬 Java 서비스 필요) |

변경 요청은 `X-CSRF-Token` 헤더(세션 API 응답)를 제출해야 합니다. 회원 ID는 클라이언트 요청 본문으로 지정할 수 없고 항상 `HttpSession`에서 결정됩니다.

## 보안 범위와 남은 작업

- 서버 세션 쿠키 HttpOnly, 세션 ID 회전, CSRF 토큰, 동일 출처 확인, 본인 데이터에 대한 권한 검사
- 비밀번호 PBKDF2-HMAC-SHA256(310000회, 랜덤 salt), 원문 비밀번호/서버 키 클라이언트 저장 금지
- 회원 탈퇴·비밀번호 변경에 현재 비밀번호 확인 요구
- 비밀번호 찾기(F108): 20분 유효·일회용 URL 토큰(서버는 해시만 저장), 이메일 확인 후 변경을 구현. **Resend 발신자 도메인 및 HTTPS 환경변수를 실제로 설정해야 메일을 보낼 수 있음**. 외부 메일 발송 실검증은 미수행. 기존 브라우저 무인증 데모는 Servlet 모드에서 비활성화
- `user_preferences`는 아직 브라우저 기반이며 향후 분리 확장을 위한 테이블 설계만 문서화
- 로그인 실패 횟수 제한, 이메일 인증(가입 시), DB 트랜잭션 경계 통합, HTTPS 설정 및 운영 보안 점검은 배포 전 추가 필요
- 실제 Kakao/TourAPI 요청과 MySQL/Tomcat 실기동 테스트는 별도 환경에서 확인 필요

## 테스트

```bash
bash web-backend/test-core.sh    # DB 없이 회원·여행 서비스 테스트
npm test                         # 기존 JS 회귀 테스트
bash algorithm-java/test.sh      # Java 최적화 엔진 자체 테스트
```

Maven/Tomcat/실제 DB가 없는 환경에서는 WAR 빌드 및 엔드투엔드 테스트가 불가능합니다. 위 테스트는 이를 대체하지 않습니다.

## v1.2 QA 추가

- `bash web-backend/qa/offline-http-test.sh`: 실제 `ApiServlet` 디스패치에 HTTP 요청을 보내는 의존성 없는 오프라인 시나리오 (테스트용 Servlet 모사, Tomcat 대체 아님)
- `python3 web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080`: Tomcat WAR 배포 이후 회원/일정 HTTP 통합 검증. **테스트 DB에서 실행** (검증용 계정 두 개 생성·삭제)
- `node tests/server-session-lifecycle.test.mjs`: 서버 세션 로그아웃 시 CSRF 캐시 초기화 검증
- 자세한 검증 한계 및 명령어: `web-backend/qa/README.md`

**이 버전의 전달 환경에는 Maven/Tomcat/MySQL과 외부 네트워크가 없어 실제 WAR 빌드·실기동 및 MySQL 영속성은 검증하지 못했습니다.** 위 스크립트를 STS/Tomcat 환경에서 실행하십시오.
