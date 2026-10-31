# TEUM 실행·수정·브라우저 QA 결과

검증일: 2026-10-31 (KST). 기준: 첨부 v1.3.1의 `00_WORK_시작하기.md`.

**로컬 실행, 수정, 실제 브라우저 촬영과 README GIF 교체를 완료했다. 외부 TourAPI는 HTTP 400으로 실제 관광지 추천이 차단되어 있으며, MySQL/JDBC 영속성은 미검증이다.**

## 검증 환경

| 항목 | 환경 |
|---|---|
| OS | Ubuntu 24.04, Linux x86_64 |
| Node | 24.22.1 |
| JDK | OpenJDK 21.0.12 (초기 환경의 Java 17 JRE에 컴파일러가 없어 별도로 준비) |
| Maven / Tomcat | 3.9.9 / Apache Tomcat 10.1.34 |
| 브라우저 | 실제 headless Chromium 153 |
| 데스크톱 / 모바일 | 1440×900 / 390×844 뷰포트 (실물 스마트폰 시험 아님) |
| 실행 URL | Node `http://localhost:4173/index.html`, Servlet/JSP `http://localhost:8080/teum/index.html` |
| 서버 저장소 | `TEUM_STORAGE=memory`; 실제 HttpSession·CSRF·서버 저장 API 사용 |
| DB / 메일 | MySQL 미설치·미검증 / Resend 메일 발송 미검증 |
| 외부 키 | 3개 존재. 사용자 제공 Kakao JS/REST 값이 서로 바뀌어 있어 실행 환경에서 바로잡음. 키 원문은 산출물 제외 |

## 실제 실행 결과

| 명령·시나리오 | 결과 | 근거 |
|---|---|---|
| `npm run check` | PASS | JS 구문·기존 도메인·통합·취향·식사·3안 회귀, 지역/시간 104개 조합 |
| `bash algorithm-java/test.sh` | PASS | Java Beam Search·2-opt 자체 검증 |
| `bash web-backend/test-core.sh` | PASS | 27 assertions |
| `bash web-backend/qa/offline-http-test.sh` | PASS | 27 assertions, 테스트 Servlet 모사 환경이며 실제 Tomcat과 별도 |
| Maven `clean package` | PASS | 실제 WAR 생성 및 ZIP 무결성 검사, 최종 코드/자산 포함 확인 |
| `tomcat-smoke.py --base-url http://localhost:8080/teum` | PASS | 실제 Tomcat에서 회원·CSRF·일정 CRUD·소유권 16 assertions |
| `node tests/backend-adapter.test.mjs` | PASS | 서버 API 어댑터 |
| `node tests/server-session-lifecycle.test.mjs` | PASS | 로그아웃 후 사용자·CSRF·초기화 캐시 재설정 |
| `npm run test:algorithm:integration` | PASS | 실제 Java 엔진 HTTP 연결 |
| `npm run test:all-courses:integration` | PASS | `TEUM_ALGORITHM_ENDPOINT=http://127.0.0.1:8787/optimize` 설정 후 당일 숙박·1박2일·Java 오프라인 fallback |
| `npm run smoke:runtime` | PASS | 키 존재 플래그 및 `.env.local` HTTP 403 |
| `npm run smoke:kakao` | PASS | 수정한 키 매핑으로 주소·키워드·역지오코딩·대중교통·도보·자동차 경로 실제 응답 |
| `npm run smoke:tour` | BLOCKED | upstream HTTP 400, `INVALID_REQUEST_PARAMETER_ERROR`, `returnReasonCode=10` |
| 브라우저 회원가입→온보딩→로그아웃→로그인 | PASS | 실제 Tomcat 인증. 테스트 전용 가명 계정 사용 |
| 브라우저 추천 3안→상세→저장→목록→재로그인 후 목록 | PASS (QA 샘플) | 관광지 공급자만 기존 `MockPlaceProvider`로 격리, Java 엔진·Tomcat 저장은 실제 실행 |
| 모바일 추천·상세·저장 | PASS (QA 샘플) | 실제 390×844 브라우저 뷰포트 조작 |
| 화면 가로 넘침·JS 실행 예외 | PASS | 15개 촬영 화면에서 `scrollWidth === innerWidth`, `pageerror=[]` |
| MySQL 재시작 후 영속성 | NOT TESTED | Memory 저장은 재시작 시 삭제. JDBC 성공으로 표시하지 않음 |
| Kakao 지도 SDK의 실제 지도 타일·도메인 승인 | NOT VERIFIED | 브라우저 외부 접근 제약으로 지도 렌더링 보장 불가. SDK fallback/미표시를 실지도 성공으로 계산하지 않음 |

명령 원문과 결과는 `logs/`, 브라우저 판정·촬영 URL은 `browser-results.json`에 포함했다. `npm run dev:java`와 같은 구성의 Node 서버 + 컴파일된 AlgorithmServer를 구동했다. 실제 Servlet/JSP도 별도 Tomcat에서 실행했다.

## 수정 사항

1. **JSP 한글 깨짐:** 전체 11개 JSP에 UTF-8 페이지 인코딩과 응답 Content-Type을 지정했다. 수정 전 실제 Tomcat 화면의 한글이 깨졌으며 수정 후 브라우저에서 정상 문구를 확인했다.
2. **좌표 빈값이 (0,0)으로 승인되는 오류:** 빈 입력과 위도 ±90·경도 ±180 범위 밖 값을 거부한다. 빈 좌표는 브라우저에서 거부되는지 검증했다.
3. **서버 세션 캐시:** 프런트 원본에 누락되어 있던 `clearServerSession`을 구현했다. 로그아웃 및 사용자 초기화 때 CSRF와 세션 초기화 캐시도 비운다. 기존 세션 회귀 테스트를 정상 원본 경로로 수정해 통과시켰다.
4. **취향 요약의 사용자 닉네임:** HTML 이스케이프를 적용해 닉네임이 마크업으로 해석되지 않도록 했다.
5. **CDN 의존:** 회원 화면의 Bootstrap 5.3.3 CSS/JS를 로컬 자산으로 포함했다. 저작권·라이선스 고지는 원본 자산에 유지했다.
6. **중복 프런트 원본:** WAR의 `webResources`가 루트 JS/CSS/이미지/vendor를 사용한다. 백엔드 안의 중복 사본을 제거했다. Java 추천, 외부 API 프록시, Servlet/JSP MVC, 회원·여행 저장 API, DB 스키마는 유지했다.
7. **README:** 기존 GIF 두 위치·상대경로를 유지하고 실제 실행 GIF로 교체했다. Node 데모와 Tomcat 서버 인증·저장 설명을 바로잡았다.
8. **실행 지원:** 기존 Windows PowerShell 안내를 유지하고 `npm run dev:tomcat -- /path/to/tomcat` 실행기를 추가했다.

## 캡처와 GIF

모든 PNG와 GIF는 실행 중인 앱을 실제 Chromium에서 촬영했다. 제거한 정적 디자인 시안을 재사용하지 않았다.

- `assets/demo/demo.gif`: 데스크톱 홈·출발지·시간 입력, 실제 TourAPI 오류, QA 샘플 추천·상세·실제 서버 저장·목록. 1080×675, 60프레임, 8fps 타임베이스, 약 766 KiB.
- `assets/demo/merged_mobile.gif`: 모바일 입력·QA 샘플 추천·상세·실제 서버 저장·목록. 390×844, 52프레임, 8fps 타임베이스, 약 175 KiB.
- 백엔드 `src/main/webapp/assets/demo/`의 두 GIF도 동일한 바이트로 교체했다.
- PNG 15개: 홈/예시 카드/온보딩/실제 API 오류/탐색/QA 추천/상세/저장/마이페이지/로그인 데스크톱, 홈/예시 카드/추천/상세/저장 모바일.

**노란 QA 배너가 있는 화면은 샘플 관광지와 예상 이동시간이다.** 외부 TourAPI 오류를 숨기지 않고 `results-live-error-desktop.png`와 GIF에 남겼다. 홈의 예시 경로 지도는 원래 앱의 도식이며 Kakao 실지도 캡처가 아니다. 여행 사진은 추가 검증 절의 실제 사진으로 교체했다.

## 남은 제한과 재현

### TourAPI

`npm run dev` 후 `npm run smoke:tour`, 또는 `explore.html`/홈에서 코스 찾기로 재현한다. `ldongCode2`, `areaBasedList2` 요청에서 HTTP 400/코드 10이 관찰됐다. WEB/ETC, 디코딩 여부를 확인해도 같은 결과다. 이것만으로 키 자체가 틀렸다고 단정할 수 없다. 공공데이터포털의 해당 서비스 활용신청·발급키·포털 테스트 응답을 대조해야 한다. 실제 관광지 데이터로 추천 품질을 검증하지 못했다.

### 영속성·지도·메일

MySQL 8에서 제공 스키마를 적용하고 `TEUM_STORAGE=jdbc`로 실행한 뒤 저장→Tomcat 재시작→재로그인→재조회가 필요하다. 이 보고서의 재로그인 테스트는 **동일한 서버 프로세스**에서 수행했다. Kakao Maps는 로컬 SDK 도메인 등록 및 지도 서비스 활성화 후 실제 렌더링을 확인해야 한다. 비밀번호 찾기 이메일 발송도 미검증이다.

## 재실행

```bash
# 프로젝트 루트. JDK 21, Node 22+, Maven, Tomcat 10.1 필요.
# .env.example을 .env.local로 복사하고 자신의 키 설정
npm run check
npm run dev:java
# 다른 터미널
npm run smoke:runtime
npm run smoke:kakao
npm run smoke:tour
# Node 종료 후 Tomcat + 별도 Java 엔진
npm run java:server
npm run dev:tomcat -- /path/to/apache-tomcat-10.1
python3 web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080/teum
```

선택 브라우저 테스트: `npm install --no-save playwright`와 `npx playwright install chromium` 후 **테스트용 Memory Tomcat/Java 서버**에서 `node tests/browser-e2e.mjs` 실행. 이 테스트는 QA 계정·일정을 생성하며, 관광지 fixture는 브라우저 요청에만 주입한다. 운영 DB를 대상으로 실행하지 않는다. 원시 프레임은 임시 경로에 생성되며 최종 ZIP에는 포함하지 않는다.

파일 정리 기준은 `../PROJECT_STRUCTURE.md`, 매체 검사는 프로젝트 루트에서 `python3 scripts/verify-media.py --check-replaced`를 따른다. `.env.local`은 개인 실행 환경용이며 배포 ZIP에는 넣지 않는다.

## 실제 사진 교체 추가 검증

- 서울숲·경복궁·북촌·한강·음식·커피·객실의 실제 사진 7장을 검색·선정하고 로컬 WebP로 최적화했다. 단순 도형 SVG 4개는 제거했다. 사진 출처·저작자·라이선스·변환 사항은 `../PHOTO_CREDITS.md`와 앱 하단의 사진 출처 페이지에 명시했다.
- 홈 예시 사진의 실제 위치에 맞춰 세 번째 카드 지역을 북촌으로 수정했다. 가상 음식점·카페·숙소에는 유형에 맞는 예시 사진을 사용하며 실제 업체 사진이라고 표시하지 않는다.
- 사진이 없는 탐색·상세·추천 카드와 로딩 실패 이미지에 로컬 사진 fallback을 적용하고 `예시 사진` 배지를 표시한다.
- 실제 Chromium에서 고의로 없는 이미지 URL을 요청해 로컬 사진으로 복구되는 것을 확인했다. Node와 Tomcat 모두 사진 7장과 출처 페이지의 HTTP 200을 확인했다.
- 사진 교체 후 회원가입·온보딩·추천 3안·상세·실제 서버 저장·재로그인·모바일 흐름을 다시 촬영했고, 15개 화면에서 문서 가로 넘침은 없었다. GIF 두 개와 예시 카드 PNG도 최신 사진으로 다시 만들었다.
- 사진 교체는 외부 TourAPI HTTP 400의 해결을 의미하지 않는다. QA 추천은 계속 샘플 데이터로 구분한다.
