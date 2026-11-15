# EnjoyTrip Spring MVC · MyBatis 최종 검증

검증일 2026-11-13 · JDK 21 · Maven 3.9.11 · Tomcat 11.0.27 · MySQL 8.4.13

| 검증 | 결과 |
| --- | --- |
| `mvn -B -f web-backend/pom.xml clean verify` | Maven 빌드 성공, `ROOT.war` 생성 |
| WAR 검사 | JSP 11개, 정적 자산, Mapper XML, Spring 클래스 및 런타임 JAR 패키징 확인 |
| 오프라인 회귀 | 기존 9단계와 Java 추천 엔진 자체 테스트 통과 |
| 실제 HTTP 통합 | 103개 검증 통과. 세션·CSRF, 관광지 유형 8개, 회원 CRUD·탈퇴 후 로그인 차단, 취향 저장, 일정 CRUD·소유권 확인 |
| 일정 트랜잭션 | 경유지 길이 제한으로 SQL 오류를 유도하고 일정과 기존 경유지가 롤백되는지 확인 |
| 저장 데이터 영속성 | Tomcat에서 WAR를 재배포한 뒤 새 세션에서 다시 로그인하여 저장한 일정을 조회 |
| 비밀번호 재설정 | 테스트 DB에 만료·유효 토큰을 넣어 만료, 단회 사용, 새 비밀번호 로그인 확인. 메일 미설정 상태의 HTTP 503 확인 |
| 브라우저 | JSP 홈, MySQL 음식점 필터 결과, 비밀번호 재설정 폼, 로그인 후 마이페이지를 확인하고 캡처 |

관광지 조회에 사용한 데이터는 격리 MySQL DB에 넣은 테스트 픽스처 8건입니다. 수업 제공 관광공사 원본 덤프, 실시간 TourAPI·Kakao와 실제 Resend 메일 발송은 이번 검증에서 확인하지 못했습니다. 사용자에게 재설정 메일을 발송하려면 `RESEND_API_KEY`, 검증된 `TEUM_FROM_EMAIL`, HTTPS `TEUM_PUBLIC_BASE_URL`이 필요합니다.

## 3차 수정본에서 바뀐 부분

- CSS가 이미 참조하던 Pretendard Variable 1.3.9 웹폰트를 기존 OFL 라이선스와 함께 포함하고 WAR 검증에 추가했습니다.
- 회원 탈퇴 응답과 탈퇴 계정의 로그인 차단을 필수 HTTP 검사에 추가했습니다.

## 제출 전 전체 검수

| 검수 항목 | 수정 및 확인 결과 |
| --- | --- |
| 저장한 일정 상세 | 일정 ID가 있는 링크에서 조회가 실패하면 안내와 저장 목록으로 돌아가는 링크를 표시. 이전 추천 일정과 저장 버튼이 노출되지 않는지 확인 |
| 관광지 상세 | DB에서만 조회한 데이터는 ‘관광지 DB’로 표시. 외부 오류 문구는 일반 텍스트로 표시 |
| 최초 실행 | README에서 Tomcat 직접 배포에 필요한 DB 스키마와 프로세스 환경변수 설정을 연결 |

갱신한 WAR를 Tomcat 11.0.27과 격리 MySQL 8.4.13에 배포했습니다. HTTP 103개 검사, WAR 123개 검사, 오프라인 회귀 9단계를 통과했습니다. Chromium 1440px 및 390px에서 가입·로그인·회원정보 수정·탈퇴, 지역별 음식점 검색·상세, 추천·저장·재조회, 잘못된 일정 링크의 복귀를 확인했습니다. 지도 키 없이 거리 기반 예상 경로를 사용했습니다. 위 표의 롤백·재배포 영속성·재설정 토큰은 앞선 검증 기록입니다.

## 실행 및 제출

- [프로젝트 README](../../README.md)와 [백엔드 실행 방법](../../web-backend/README.md)
- [개선된 요구사항](01_REQUIREMENTS_TRACEABILITY.md)
- [클래스 다이어그램](06_CLASS_DIAGRAM.md) · [PNG](SpringMyBatis_Class_Diagram.png)
- Tomcat 11에 배포할 파일 `deploy/ROOT.war`. 배포 전 MySQL 스키마를 준비하고 `TEUM_DB_URL`, `TEUM_DB_USER`, `TEUM_DB_PASSWORD`를 설정합니다. 서버 기동 후 `/index.html`로 접속합니다.
- 격리 환경에서 테스트를 재현하려면 프로젝트 루트에서 `bash web-backend/qa/run-live-docker.sh`를 실행합니다. 이 스크립트는 Docker를 사용하며 이번 검증에서는 Tomcat과 MySQL을 직접 실행했습니다.
- 실제 관광지로 시연할 때는 수업 제공 덤프를 적용합니다. 테스트 픽스처는 별도 테스트 DB에만 적용합니다.

## 실행 화면

| 화면 | 파일 |
| --- | --- |
| 홈 | [01-home.png](screenshots/01-home.png) |
| 음식점 유형 필터 | [02-tourism-filter.png](screenshots/02-tourism-filter.png) |
| 비밀번호 재설정 폼 | [03-password-reset.png](screenshots/03-password-reset.png) |
| 로그인 후 마이페이지 | [04-profile.png](screenshots/04-profile.png) |
| 모바일에서 없는 일정 열기 | [05-missing-trip-mobile.png](screenshots/05-missing-trip-mobile.png) |

## 산출물 확인값

- `deploy/ROOT.war` SHA-256 `08194cb0e0bcd589b7e8eeed0ab0e7132029fc5349503b691f0d0f46cca25cd9`
- WAR PACKAGING PASS: 123 checks (actual WAR inspected)
