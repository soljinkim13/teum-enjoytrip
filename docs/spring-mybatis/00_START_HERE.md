# TEUM / EnjoyTrip — Spring MVC + MyBatis 전환 패키지

> 기준일: 2026-11-13  |  근거: `자바전공_enjoytrip_16_07_스프링.pdf` (17쪽), 사용자 제공 원본 ZIP  
> Maven·Tomcat·MySQL 실행 결과와 화면은 [최종 검증 기록](10_FINAL_VERIFICATION.md)을 참고하세요.

## 목적
기존 TEUM의 JSP/JavaScript/추천 엔진/데이터 스키마를 유지하면서, 7회차 Web Spring PJT의 필수 기능을 Spring MVC와 MyBatis를 통해 구현한다.

## 이번에 적용한 내용
- `pom.xml`: Spring Framework `7.0.10`, MyBatis-Spring `4.1.0`, Servlet `6.1`, MySQL Connector/J 추가.
- `WebAppInitializer`로 `DispatcherServlet`을 `/`에 등록하며 `SpringConfig`에서 MVC, DataSource, MyBatis, 트랜잭션 구성.
- 기존 `ApiServlet`·`PageServlet`·`RuntimeServlet`의 자동 Servlet 등록 제거. 클래스는 레거시 테스트 비교용으로 보존.
- 새 Spring Controller: 페이지, 관광지, 인증, 회원·취향, 여행 일정, 런타임 설정.
- 새 MyBatis Mapper XML/Interface: 관광지, 회원, 일정·경유지, 취향, 재설정 토큰.
- 기존 Service의 비즈니스 검증/JSON 응답 계약 보존. `@Bean`으로 등록하여 Spring이 관리.
- 트랜잭션: 일정·취향 저장, 회원 탈퇴, 비밀번호 재설정 확인.
- 기존 외부 API 프록시 및 별도 추천 서버 중계 Servlet은 기능 보존을 위해 현 상태 유지.

## 문서 순서
1. `01_REQUIREMENTS_TRACEABILITY.md`: 요구사항 원문에 대한 기능별 구현 위치·누락·테스트.
2. `02_CURRENT_TO_TARGET.md`: 아키텍처, 클래스, DB 구조, 전환 의사결정.
3. `03_API_MAPPER_SPEC.md`: 요청 경로, 컨트롤러, Mapper XML, 트랜잭션.
4. `04_TEST_AND_HANDOFF.md`: 확인된 테스트, 미검증 항목, STS/Tomcat 실행 절차.
5. `05_DECISIONS_AND_RISKS.md`: 범위, 위험, 후속 개선 선택지.

## 충족 판단
**정적 설계·소스 구현:** 필수 F101~F103, F107~F108에 해당하는 Controller·Service·Mapper 연결을 작성함.  
**필수 기능 확인 범위**는 [최종 검증 기록](10_FINAL_VERIFICATION.md)에 정리했습니다.

## 제출 패키지

- 프로젝트 루트의 `README.md`, [개선 요구사항](01_REQUIREMENTS_TRACEABILITY.md), [클래스 다이어그램](06_CLASS_DIAGRAM.md), 구현 소스와 [실행 화면](10_FINAL_VERIFICATION.md#실행-화면).
- `deploy/ROOT.war`는 Tomcat 11의 `webapps`에 배포할 수 있습니다. 실행 환경변수와 MySQL 준비 방법은 백엔드 README를 참고하세요.

## 제출 전 필수 확인
```
mvn -f web-backend/pom.xml clean package
python -X utf8 scripts/setup-db.py --check
# Tomcat 11에 target/ROOT.war를 배포 후 브라우저/API 직접 확인
python web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080
```
- 로그인 테스트는 빈 실습 DB에서 수행할 것. 로컬 메일 발송은 별도 Resend API 설정 필요.
- 예전 오프라인 HTTP 테스트는 **레거시 ApiServlet 경로**를 검사하므로 Spring MVC 전환 자체의 통합 검증이 아니다.
- `web-backend/README.md`는 새 실행 방법의 기준 문서다.

## 2차 검증 보강 (2026-11-13)

- [08_SECOND_PASS_QA.md](./08_SECOND_PASS_QA.md) — 신규 MyBatis Repository 오프라인 38개 검증, 회원 record 바인딩 위험 완화, STS 환경변수 설정, 실빌드 검증 절차.

### 3차 자동 통합 검증 추가 (2026-11-13)

개별 수동 검증 외에 `bash web-backend/qa/run-live-docker.sh`를 사용하면 Linux Docker 환경에서 Maven WAR 빌드, 테스트 전용 MySQL과 Tomcat 구동, 필수 API의 통합 테스트, 리소스 정리까지 수행합니다. 이 스크립트는 Docker 환경에서 실행합니다. 이번 작업의 실제 로컬 실행 결과는 [최종 검증 기록](10_FINAL_VERIFICATION.md)에 있습니다. 오프라인 검증은 `bash web-backend/qa/run-offline-verification.sh`에서 수행합니다. 상세: [`09_THIRD_PASS_VERIFICATION.md`](09_THIRD_PASS_VERIFICATION.md).
