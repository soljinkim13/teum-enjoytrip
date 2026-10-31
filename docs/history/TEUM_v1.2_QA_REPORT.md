# TEUM EnjoyTrip Web Backend v1.2 — QA 및 변경 결과

검증 기준: 2026-10-30, Java 21 / Node.js 22, 네트워크 제한된 실행 환경.

## 변경 범위

- 기존 관광지 조회, 3종 여행 추천, Java 알고리즘 코드 유지.
- Servlet `ApiServlet.body()`에서 `getInputStream()` 호출을 1회로 고정하여 HTTP 요청 본문 읽기 신뢰성 개선.
- 로그아웃/탈퇴 후 프런트엔드의 서버 세션/CSRF 토큰 캐시 초기화. 별도 세션 수명주기 테스트 추가.
- 회원·여행 일정 API에 대한 HTTP 시나리오를 신규 추가. 서버 생성 userId와 입력된 ownerUserId 분리, CSRF, 다른 사용자 일정 권한 거부 검증.
- 기존 아이보리/엽서 디자인 유지하면서 메인/취향 온보딩/저장한 일정의 어절 단위 줄바꿈·텍스트 크기·보조 문구 개선.
- 저장한 일정의 로그인 계정 저장 vs 브라우저 임시 저장 구분 문구 추가.
- 여행 상세의 참고 사항은 가장 우선적인 1건만 바로 표시하고, 나머지는 펼쳐서 볼 수 있도록 정리. 경로 추정값 여부를 명확히 표시.
- F106 뉴스 크롤링, F109 공지사항, F110 공유게시판 제외 유지. F105, F111~F114 추가 구현하지 않음.

## 수행한 테스트

| 검증 | 결과 | 근거 |
|---|---|---|
| Java 회원/여행 Service/Memory Repository | PASS | `bash web-backend/test-core.sh` — 27 assertions |
| HTTP 요청·응답/세션/CSRF/소유권 (테스트용 Servlet 모사) | PASS | `bash web-backend/qa/offline-http-test.sh` — 27 assertions |
| 모든 Servlet Java 클래스의 오프라인 테스트용 Jakarta 인터페이스 기반 컴파일 | PASS | 상기 HTTP 스크립트의 `javac` 단계 |
| 프런트 서버 API 어댑터 | PASS | `node tests/backend-adapter.test.mjs` |
| 로그아웃 후 세션 캐시 초기화 | PASS | `node tests/server-session-lifecycle.test.mjs` |
| 기존 프런트엔드 회귀 테스트 | PASS | `npm test` |
| 기존 Java 여행 추천 알고리즘 | PASS | `bash algorithm-java/test.sh` |
| JSP 시각/반응형 렌더링 | 미검증 | 브라우저 접근 정책에 의해 로컬 화면 캡처 차단 |
| 실제 Maven WAR 패키징 | 미검증 | 현 환경에 Maven 설치 없음 |
| 실제 Tomcat 10.1/11 구동 | 미검증 | 현 환경에 Tomcat 설치 없음 |
| MySQL 저장소 및 서버 재시작 후 영속성 | 미검증 | 현 환경에 MySQL 구성 없음 |
| 외부 관광 API/지도/비밀번호 메일 발송 | 미검증 | 실제 서비스 키 및 네트워크 연결 필요 |

## 실제 Tomcat 테스트 방법

1. Java 21, Maven 3.9+, Tomcat 10.1 이상(또는 11) 설치.
2. 프로젝트 루트에서 `mvn -f web-backend/pom.xml clean package` 실행.
3. `web-backend/target/ROOT.war`를 Tomcat에 배포.
4. `python3 web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080` 실행 (테스트용 DB에서 수행).
5. 영속성을 확인하려면 `TEUM_STORAGE=jdbc` 및 DB 스키마를 적용한 뒤, 일정 저장 → 서버 재시작 → 다시 로그인 → 저장 일정 재조회.
6. 외부 API 키 설정 후 관광지·지도·이동 경로 및 메일 기능을 별도 검증.

## 차후 결정/검증 필요

- `user_preferences`는 여전히 브라우저 기반이며, 확장 시 서버 Repository로 옮겨야 함.
- 서버 DB를 운영에 사용할 경우 이메일 확인, 로그인 시도 횟수 제한, HTTPS, 트랜잭션 일관성 등을 추가 점검.
- 이 버전의 UI 수정은 핵심 화면 가독성을 중심으로 한 1차 반영이며, 전체 서비스 디자인 확정/전면 변경을 의미하지 않음.
