# Java 알고리즘 아키텍처 및 통합 가이드

## 1. 실행 구조

```text
[브라우저: resultPage.js]
     |
     v
[generatePlans.js: 점수/후보 생성] ──> [기존 일정 생성 및 검증]
     |                                  ^
     v                                  |
[javaOptimizer.js: 추정 이동시간 행렬 생성]   |
     | POST /api/algorithm/optimize    |
     v                                  |
[Node dev-server.mjs: 로컬 프록시]      |
     | POST 127.0.0.1:8787/optimize  |
     v                                  |
[Java AlgorithmServer + Beam Search + 2-opt]
     | 관광지 ID 목록                 |
     +----------------------------------+
      자바 후보를 기존 Provider로 검증 후 채택
```

## 2. 개발 실행법

JDK 21+, Node.js 22+ 필요. 기본 정적 개발 서버와 Java 서버의 HTTP 포트는 각각 `127.0.0.1:4173`, `127.0.0.1:8787`이다.

```bash
npm run dev:java
```

개별 실행은 터미널 1 `./algorithm-java/run.sh`, 터미널 2 `npm run dev`로 실행. Windows PowerShell에서는 `javac -encoding UTF-8 -d algorithm-java/build algorithm-java/src/*.java`처럼 컴파일하고, `java -cp algorithm-java/build AlgorithmServer`를 실행하면 된다. Bash 스크립트는 macOS/Linux용이다.

검증:

```bash
./algorithm-java/test.sh
npm test
curl http://127.0.0.1:4173/api/algorithm/health
npm run test:algorithm:integration
npm run bench:algorithm
```

## 3. 연결 계약

요청 JSON: `places`, `travelTimeMatrix`, `availableMinutes`, `safetyBufferMin`, `targetCount`, `minCount`, `requiredFood`, `beamWidth`, `maxProposals`, `max2OptPasses`.

- `travelTimeMatrix` 크기: (n+2)×(n+2), 0=출발지, 1..n=관광지, n+1=종료지.
- `places` 순서와 행렬 인덱스가 일치해야 한다.
- `score`는 `scorePlacePreference`의 0..1 값, 식사 수는 정수, 이동시간/체류시간은 분.
- `POST /api/algorithm/optimize` 응답: `algorithm`, `proposals`, `expandedStates`, `beamNanos`, `twoOptNanos`.
- 응답의 `proposals[].ids`는 기존 관광지 객체로 역매핑하고 중복·누락을 재검사한다.
- Java가 제안한 방문 순서는 기존 Kakao/Estimated 경로 Provider로 재확인한다.

## 4. 코드 통합 범위

- **추가:** `algorithm-java/src/{Json,OptimizationEngine,AlgorithmServer,AlgorithmSelfTest}.java`.
- **추가:** `js/features/recommendation/javaOptimizer.js`: JSON 요청/응답, 추정 행렬 준비.
- **변경:** `js/features/recommendation/generatePlans.js`: 검증된 Java 후보만 기존 계획보다 점수가 나으면 적용.
- **변경:** `dev-server.mjs`: 안전한 로컬 고정 포트 Java 프록시.
- **변경:** `js/pages/resultPage.js`: Java 후보의 최종 채택 건수를 진단 문구에 표시.
- **추가:** `scripts/dev-with-java.mjs` 및 통합 테스트·benchmark.

## 5. 제한사항과 운영 배포

기존 정적 호스팅(Vercel/Cloudflare 등)에서는 Java 프로세스를 직접 실행할 수 없다. 현재 개발 서버의 Java 프록시는 **로컬 개발용**이며 운영 배포가 아니다. Java 서버가 없으면 타임아웃/503으로 기존 추천을 유지한다. 운영에 반영하려면 Java 서버를 별도로 호스팅하고, 정적 도메인의 `/api/algorithm/*`를 백엔드로 프록시하거나 동등한 서버 엔드포인트를 만들어야 한다. 공개 배포 시 인증·요청 제한·CORS·로그 정책·계산 자원 한도 추가 검토가 필요하다.

숙소 포함 당일도 종료 지점을 숙소로 둔 Java 탐색으로 처리하며, 1박2일은 숙소로 나눈 날짜별 탐색을 실행한다. Java와 최종 일정 검증에서 식사시간·최대 100분 대기를 처리하되 운영시간이 확인되지 않은 관광지에 대해서는 경고를 유지한다. Java 측 입력 검증은 요청 크기·후보 수·숫자 범위를 제한한다.
