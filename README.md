# 틈 TEUM — EnjoyTrip

출발지, 여행 취향, 귀가 시간을 바탕으로 국내 여행 일정을 추천하는 서비스다. 지역·유형별 관광지를 검색할 수 있으며, 회원별 여행 취향과 저장 일정을 MySQL에서 관리한다.

- 당일·1박 2일 여행 일정 세 가지 추천
- 시도·시군구·유형별 검색, 주변 관광지 및 상세 정보 조회
- 회원가입·로그인, 여행 취향 저장, 일정 저장·조회·수정·삭제

## 사용 흐름

![메인 화면의 여행 조건 입력 폼](07-screenshots/01-home-desktop.jpg)

[태블릿 화면](07-screenshots/01-home-tablet.jpg) · [모바일 화면](07-screenshots/01-home-mobile.jpg)

### 1. 가입과 취향 설정

회원가입 후 선호하는 장소 유형과 여행 속도를 고른다. 저장한 취향은 추천 일정에 반영되며 마이페이지에서 바꿀 수 있다.

![문화·전시와 카페를 고른 여행 취향 설문](07-screenshots/02-travel-preference.jpg)

### 2. 여행 조건 입력

홈에서 출발지, 출발·귀가 시간, 일정 유형, 이동수단을 정하고 **여행 코스 찾기**를 누른다. 화면 예시는 서울시청에서 10시에 출발해 19시에 귀가하는 당일 일정이다. [여행 조건 입력 예시](07-screenshots/03-planner.jpg)

### 3. 추천 일정 비교

추천 일정 세 개의 방문 장소와 예상 시간을 비교한다. 원하는 일정을 선택하면 상세 화면에서 시간대별 방문 순서와 이동 정보를 확인할 수 있다. 화면 예시의 이동시간은 거리 기반 예상값이다.

![비교할 수 있는 추천 일정 세 개](07-screenshots/04-recommendations.jpg)

![선택한 일정의 상세 정보와 저장 버튼](07-screenshots/05-itinerary.jpg)

### 4. 일정 저장과 다시 보기

일정 상세에서 **이 일정 저장하기**를 누른다. 상단 메뉴의 **저장한 틈**에서 같은 일정을 다시 열거나 삭제할 수 있다.

![저장한 틈 목록에 표시된 여행 일정](07-screenshots/06-saved-trips.jpg)

### 5. 여행지 탐색

**여행지 둘러보기**에서 지역, 시·군·구, 유형을 선택해 관광지를 검색한다. 결과 카드를 누르면 여행지 상세 정보가 열린다.

![서울 종로구의 문화 여행지 검색 결과](07-screenshots/07-explore.jpg)

## 디렉터리

```text
EnjoyTrip_Framework/
├── 01-backend/       Spring MVC·MyBatis 백엔드
│   ├── pom.xml
│   ├── src/main/java/                 Controller, Service, Repository, Mapper
│   ├── src/main/resources/            Mapper XML, DB 스키마
│   ├── src/main/webapp/WEB-INF/views/   Tomcat에서 렌더링하는 JSP
│   ├── src/test/                      Java 테스트
│   └── qa/                            백엔드·Tomcat 검증 도구
├── 02-frontend/      HTML 데모와 JSP 공용 JS·CSS·이미지·글꼴
├── 03-algorithm/     Java 추천 최적화 엔진
├── 04-scripts/       실행·빌드·DB 초기화 스크립트
├── 05-tests/         프런트엔드 회귀·통합 테스트
├── 06-deploy/        Tomcat 11에 직접 배포할 ROOT.war
├── 07-screenshots/   README 사용 흐름 캡처
├── .env.example
├── package.json
└── README.md
```

Spring MVC가 요청을 처리하고 MyBatis Mapper가 MySQL을 조회한다. Maven은 `02-frontend/`의 정적 자산을 JSP와 함께 WAR에 패키징한다.

## 실행 환경

- Java 21, Apache Tomcat 11, MySQL 8
- 소스 빌드와 자동 실행에는 Maven 3.9 이상, 실행 스크립트에는 Node.js 22 이상
- DB 초기화에는 Python 3, `mysql` CLI, 수업에서 제공한 `SSAFY_TRIP_Dump.sql`

## 실행

### 1. 환경 변수

저장소 루트에서 `.env.example`을 복사한 뒤 `.env.local`에 DB 계정을 입력한다.

```powershell
if (-not (Test-Path .env.local)) { Copy-Item .env.example .env.local }
```

```dotenv
TEUM_DB_URL=jdbc:mysql://127.0.0.1:3306/ssafy_trip?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Seoul
TEUM_DB_USER=본인_DB_계정
TEUM_DB_PASSWORD=본인_DB_비밀번호
TEUM_HTTP_PORT=18080
```

Kakao 지도·경로를 쓰려면 `KAKAO_JS_KEY`와 `KAKAO_REST_API_KEY`를 설정한다. 추가 관광지 상세 조회에는 `TOUR_API_KEY`를 사용한다. 회원의 비밀번호 재설정 메일 발송에는 `RESEND_API_KEY`, `TEUM_FROM_EMAIL`, `TEUM_PUBLIC_BASE_URL`이 필요하다.

### 2. DB 초기화

빈 데이터베이스를 대상으로 실행한다. 초기화 스크립트가 [DB 스키마](01-backend/src/main/resources/db/schema.sql)를 적용하고 덤프의 관광지 데이터를 적재한다. 테이블이 이미 있는 데이터베이스에서는 `db:check`로 확인한다.

```powershell
npm.cmd run db:setup -- --dump "C:/자료/SSAFY_TRIP_Dump.sql"
npm.cmd run db:check
```

### 3. Tomcat 실행

저장소 루트에서 실행하고 설치한 Tomcat 경로를 인자로 넘긴다. 아래 명령은 `.env.local`을 읽고, 소스를 빌드한 뒤 `01-backend/target/tomcat-local/`에 별도 Tomcat 실행 환경을 만든다.

```powershell
npm.cmd run dev:tomcat -- "C:/ssafy/apache-tomcat-11.0.27"
```

기본 접속 주소는 [http://127.0.0.1:18080/teum/index.html](http://127.0.0.1:18080/teum/index.html)이다.

### WAR 직접 배포

[06-deploy/ROOT.war](06-deploy/ROOT.war)를 Tomcat의 `webapps/`에 배포한다. Tomcat 시작 전에 `TEUM_DB_URL`, `TEUM_DB_USER`, `TEUM_DB_PASSWORD`를 **Tomcat 프로세스 환경 변수**로 설정한다. 기본 포트 8080에서 `ROOT.war`의 주소는 [http://localhost:8080/index.html](http://localhost:8080/index.html)이다.

소스에서 WAR를 다시 만들려면 저장소 루트에서 다음 명령을 실행한다. 빌드 결과는 `01-backend/target/ROOT.war`에 생성된다.

```powershell
mvn -f 01-backend/pom.xml clean package
```

### STS 실행

STS에서 **Existing Maven Projects**로 `01-backend/`의 [pom.xml](01-backend/pom.xml)을 가져온다. JDK 21과 Tomcat 11을 연결하고 **Run Configurations → Environment**에 DB 환경 변수 세 개를 등록한다. 프런트엔드 자산을 포함한 배포는 Maven으로 생성한 WAR를 사용한다.

### Node 데모

`npm run dev`로 [http://127.0.0.1:4173/index.html](http://127.0.0.1:4173/index.html)에서 브라우저 데모를 실행한다. MySQL 연동을 확인하려면 Tomcat을 사용한다. Java 추천 엔진까지 함께 실행하려면 `npm run dev:java`를 사용한다.

## 검증

저장소 루트에서 실행한다.

```powershell
npm.cmd run check
npm.cmd run test:db-adapter
python -X utf8 04-scripts/verify-media.py
```

Linux와 Bash 환경에서는 백엔드 오프라인 검사를 실행할 수 있다. Docker 통합 테스트는 별도 MySQL과 Tomcat을 띄워 HTTP 흐름을 검증한다.

```bash
bash 01-backend/qa/run-offline-verification.sh
bash 01-backend/qa/run-live-docker.sh
```

[사진 출처](02-frontend/assets/images/photos/credits.htm) · [글꼴 라이선스](02-frontend/assets/vendor/fonts/OFL.txt)
