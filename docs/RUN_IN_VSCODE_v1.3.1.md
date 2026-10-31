# TEUM v1.3.1 — VS Code (Windows) 완전 실행 가이드

이 가이드는 **실제 실행**을 기준으로 작성했습니다. 두 경로가 다릅니다.

- A. **빠른 디자인/추천 확인:** Node.js + Java 추천 서버, http://localhost:4173. 회원정보는 브라우저 데모입니다.
- B. **과제용 실제 Servlet/JSP 실행:** Java 21 + Maven + Tomcat 10.1 + (권장) MySQL 8, http://localhost:8080/teum/index.html. 서버 회원/일정 저장 API를 사용합니다.

## 0. ZIP을 해제하고 VS Code에서 폴더 열기

압축을 해제한 뒤 **내부 `TEUM` 폴더**를 File > Open Folder로 엽니다. 터미널에서 `package.json`, `dev-server.mjs`, `web-backend/`가 보여야 합니다.

## 1. 설치 및 버전 확인 (VS Code PowerShell)

```powershell
node -v       # Node.js 22 이상 권장
npm -v
java -version # JDK 21
javac -version
mvn -version  # Tomcat 빌드할 경우 Maven 3.9 이상
```

설치 사이트: https://nodejs.org/ · https://adoptium.net/ · https://maven.apache.org/download.cgi · https://tomcat.apache.org/download-10.cgi · https://dev.mysql.com/downloads/mysql/

설치 후 VS Code를 다시 열어 PATH 변경을 반영하세요. `mvn`이 명령어로 인식되지 않으면 Maven의 `bin` 디렉터리를 PATH에 추가하세요. VS Code Java Extension Pack은 편리하지만 실행에 필수는 아닙니다.

## 2. API 키 발급 (총 3개)

### 2-1. Kakao JavaScript 지도 키 + REST API 키

1. https://developers.kakao.com/ 접속 → 로그인 → 내 애플리케이션 → 애플리케이션 생성
2. 앱 선택 → **카카오맵 > 사용 설정 > ON**. 이 단계가 빠지면 지도 API가 작동하지 않을 수 있습니다.
3. **앱 > 플랫폼 키**에서 JavaScript 키와 REST API 키를 각각 확인합니다. 어드민 키를 사용하지 마세요.
4. **JavaScript 키 > JavaScript SDK 도메인**에 로컬 도메인을 등록합니다.

```text
http://localhost:4173
http://localhost:8080
```

실제 접속 호스트가 `127.0.0.1`이거나 다른 도메인이라면 해당 도메인도 별도로 등록해야 할 수 있습니다.

자동차 길찾기는 카카오모빌리티 서비스 사용 권한/쿼터에 따라 별도로 동작 여부를 확인해야 합니다. 대중교통 및 도보 API도 앱 정책에 따라 제한될 수 있습니다. 키만 넣었다고 경로 API 전부가 승인되는 것은 아닙니다.

### 2-2. 한국관광공사 국문 관광정보 서비스_GW

1. https://www.data.go.kr/data/15101578/openapi.do 접속 → 로그인
2. **활용신청** 후 승인을 확인합니다. 개발계정의 자동승인 여부는 포털에서 확인합니다.
3. 마이페이지 / 데이터 활용 → 해당 API의 **서비스키(Decoding)** 복사
4. `KorService2`의 주요 메서드(`ldongCode2`, `areaBasedList2` 등)가 동작하는지 이후 스모크 테스트로 검증합니다.

**주의:** 인코딩된(Encoding) 키가 아니라 **디코딩(Decoding) 키**를 붙여넣으세요. 백엔드가 URL 인코딩을 처리합니다.

## 3. 키 파일 만들기 — 단 한 곳만

```powershell
Set-ExecutionPolicy -Scope Process Bypass
.\scripts\setup-keys.ps1
```

VS Code에서 생성된 프로젝트 루트 `.env.local`을 열어 **실제 값만** 넣습니다:

```dotenv
KAKAO_JS_KEY=여기에_카카오_JavaScript_키
KAKAO_REST_API_KEY=여기에_카카오_REST_API_키
TOUR_API_KEY=여기에_TourAPI_Decoding_키
TEUM_STORAGE=memory
```

`js/config/keys.local.js`는 **생성하지 않습니다**. 이 버전은 Node와 Tomcat 모두 서버 프록시로 TourAPI/REST 키를 보호합니다. `KAKAO_JS_KEY`는 지도 SDK 사용을 위해 브라우저에 전달되는 공개 플랫폼 키이며 도메인 설정이 필요합니다.

키 값이나 `.env.local` 내용을 GitHub, 채팅, 스크린샷, 공유 ZIP에 넣지 마세요. 서버 재시작 후 키 설정이 반영됩니다.

## A. 바로 실행: Node 개발 서버 + Java 추천 엔진

### A-1. 앱 화면 및 관광 API 확인

```powershell
npm run check
npm run dev
```

브라우저 `http://localhost:4173/index.html` → 출발지·시간 입력 → 여행지 탐색으로 확인합니다. 이전 저장 데이터가 있으면 새 브라우저 프로필/시크릿 창에서 데모 테스트도 가능합니다.

### A-2. Java 추천까지 함께 실행 (터미널에서 Ctrl+C로 기존 Node 서버 종료)

```powershell
npm run dev:java
```

한 명령으로 Node(4173) + Java 알고리즘(8787)을 기동합니다. 같은 두 서버가 이미 실행 중이면 포트 충돌이 발생합니다.

다른 **새 터미널**에서:

```powershell
Invoke-RestMethod http://localhost:4173/api/runtime-config
Invoke-RestMethod http://localhost:4173/api/algorithm/health
npm run smoke:tour
npm run smoke:kakao
```

- `runtime-config`: JS 키 값과 Tour/Kakao REST 키의 **존재 여부**만 확인합니다. REST 키 값은 노출되면 안 됩니다.
- `smoke:tour`: 실제 한국관광공사 응답 검증. 개발자 키 승인·쿼터·네트워크에 따라 실패할 수 있습니다.
- `smoke:kakao`: 주소/키워드/역지오코딩 및 여러 경로 API 확인. 경로 일부가 권한 문제로 실패하면 로그를 확인하세요.
- `http://localhost:4173/.env.local`은 **403 Forbidden**이 정상입니다.

**중요:** Node 모드의 회원가입 및 여행 저장은 브라우저 데모이며 실제 Servlet·DB 저장이 아닙니다. 과제의 서버 회원·여행 저장까지 확인하려면 B로 진행합니다.

## B. 실제 백엔드: Tomcat 10.1 + MySQL

### B-1. MySQL을 연결하려면 (권장)

MySQL Server 8 설치 및 실행, MySQL Workbench 로그인 후 새 SQL 탭에서 실행:

```sql
CREATE DATABASE IF NOT EXISTS teum CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'teum_app'@'localhost' IDENTIFIED BY '여기에_강력한_DB_비밀번호';
GRANT SELECT, INSERT, UPDATE, DELETE ON teum.* TO 'teum_app'@'localhost';
USE teum;
```

이후 **`web-backend/src/main/resources/db/schema.sql`의 전체 SQL을 실행**합니다. 테이블 `users`, `trips`, `trip_stops`, `password_reset_tokens`가 생성되어야 합니다. 위 DB 비밀번호 문자열은 본인 값으로 바꾸고 공유하지 마세요.

`.env.local`에서:

```dotenv
TEUM_STORAGE=jdbc
TEUM_DB_URL=jdbc:mysql://localhost:3306/teum?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Seoul
TEUM_DB_USER=teum_app
TEUM_DB_PASSWORD=여기에_설정한_DB_비밀번호
```

추가한 값은 기존의 3개 API 키 아래에 입력합니다. **URL의 `&` 문자는 그대로 유지**합니다.

MySQL 없이 서버 기능부터 확인하려면 `TEUM_STORAGE=memory`를 유지하세요. 서버 재시작 시 회원과 여행 일정이 사라집니다.

### B-2. Tomcat 빌드 및 실행

Tomcat 10.1 ZIP을 내려받아 예를 들어 `C:\tools\apache-tomcat-10.1.x`에 압축 해제합니다. `bin/catalina.bat`이 존재해야 합니다.

**A의 Node 서버는 종료해도 되고, Java 추천 서버만 별도로 띄워둘 수 있습니다.**

새 터미널 1: Java 추천 서버만 실행:

```powershell
npm run java:server
```

새 터미널 2: 백엔드 자동 빌드·배포·실행:

```powershell
.\scripts\run-tomcat.ps1 -TomcatHome "C:\tools\apache-tomcat-10.1.x"
```

스크립트가 `.env.local`을 현재 Tomcat 프로세스의 환경변수로 주입하고, `mvn -f web-backend/pom.xml clean package`를 수행하여 `web-backend/target/ROOT.war`를 생성합니다. 이를 `Tomcat/webapps/teum.war`로 복사한 다음 `catalina.bat run`으로 실행합니다.

**실제 주소:** `http://localhost:8080/teum/index.html`

루트 `http://localhost:8080/`은 Tomcat의 기본 페이지일 수 있습니다. **반드시 `/teum/index.html`로 접속**하세요.

### B-3. 실제 백엔드 API 테스트

새 터미널 3에서:

```powershell
python --version
python web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080/teum
$env:TEUM_BASE_URL="http://localhost:8080/teum"
npm run smoke:tour
npm run smoke:kakao
```

`tomcat-smoke.py`는 테스트용 계정 2개를 만들고 회원가입→로그인→여행 생성·조회·수정·삭제→타 계정 접근 차단을 확인합니다. **로컬 개발 DB에서만** 실행하세요.

브라우저에서 직접 확인할 순서:

1. `signup.html`: 가입 → `login.html`: 로그인
2. `index.html`: 출발지와 여행 시간 입력 → `explore.html`: 관광지 검색
3. `result.html`: 추천 코스 생성 → `detail.html`: 확인/저장
4. `saved.html`: 서버에 저장한 코스 확인
5. Tomcat `Ctrl+C` → **같은 명령으로 재시작** → 다시 로그인 → 저장 일정 남아 있는지 확인 (JDBC일 때만)

`mysql` Workbench에서 `SELECT COUNT(*) FROM teum.users; SELECT COUNT(*) FROM teum.trips;`로 실제 저장을 확인할 수 있습니다.

## 흔한 오류

| 증상 | 원인과 대처 |
|---|---|
| `node` 명령 없음 | Node 22 이상 설치 후 VS Code 재시작 |
| `mvn` 명령 없음 | Maven 설치 및 `bin`을 PATH에 추가 |
| `javac` 없음 | JRE가 아닌 JDK 21 설치, JAVA_HOME 및 PATH 확인 |
| `Port 4173/8787 is already in use` | 이미 실행한 Node/Java 서버를 Ctrl+C로 종료 |
| `HTTP 403` 키 설정 | 카카오맵 ON 및 JS SDK 도메인(실제 호스트/포트) 확인 |
| `TOUR_API_KEY_MISSING` | `.env.local`의 TOUR_API_KEY 누락; 서버 재시작 |
| `KAKAO_REST_API_KEY_MISSING` | Kakao REST 키 누락; 서버 재시작 |
| `invalid service key` 또는 TourAPI 403 | TourAPI 활용신청 승인, Decoding Key, 쿼터 확인 |
| 지도만 빈 화면 | 카카오 JS 키/SDK 도메인/카카오맵 활성화/브라우저 개발자 도구 확인 |
| 경로만 추정값 | Kakao REST/Mobility 경로 API 권한, 요청 제한, 서비스 상태 확인 |
| `HTTP 404` on 8080 | `http://localhost:8080/teum/index.html`로 접속; teum.war 배포 로그 확인 |
| `No database selected` | MySQL Workbench에서 `USE teum;` 실행 |
| MySQL 접속 실패 | MySQL 서비스 구동, 3306 포트, 계정/비밀번호, `TEUM_DB_URL` 확인 |
| 서버 재시작 후 일정 사라짐 | `TEUM_STORAGE=memory` 사용 중. JDBC로 전환해야 영속화됨 |
| 비밀번호 찾기 메일 미발송 | 별도 `RESEND_API_KEY`, `TEUM_FROM_EMAIL`, `TEUM_PUBLIC_BASE_URL` 필요 (선택 기능) |

## 보안

`.env.local`과 REST/TourAPI 비밀키가 담긴 파일은 공유하거나 Git에 커밋하지 않습니다. Node 정적 서버는 민감 파일을 403 처리합니다. `.env.local`은 **업로드 전에 ZIP에서 제거**하고, 개발 서버는 `127.0.0.1`에만 바인딩됩니다. JSP/Tomcat은 서버 프로세스 환경변수를 사용합니다.

## 검증 범위

이 패키지에서는 Node 서버 실제 로컬 HTTP 상태, 키 노출 차단, JavaScript/Java 회귀 테스트를 확인했습니다. **실제 발급받은 API 키, Tomcat, Maven WAR 빌드, MySQL 영속성은 사용자의 로컬 환경에서 검증해야 합니다.**
