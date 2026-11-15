# 3차 자체 검증 — 자동 통합 테스트 구성

**일자:** 2026-11-13  
**기준:** `EnjoyTrip_Spring_MyBatis_2차검증_수정프로젝트.zip`  
**판정:** 오프라인 Java·프런트·정적 검증 통과 / 실서버 통합 자동화 추가 / 실서버 실행 미검증

## 1. 실제 완료한 작업

- Spring Controller **실제 Java 메서드 소스**를 테스트용 Spring/Servlet API 스텁으로 컴파일·호출하는 테스트 추가 (`verify-spring-controllers-offline.sh`, `qa/src/spring/com/teum/SpringControllerOfflineTest.java`).
- Spring Controller의 로그인·회원가입, CSRF, 회원 조회·수정·삭제, 취향 저장/조회, 여행 CRUD·소유권 검사 등을 **37개 assert**로 검증.
- JSP 11개와 JSP에서 참조하는 CSS/JS/사진 파일을 검사하는 배포 구조 검사 추가 (`check-web-packaging.py`). 정적 파일·POM **102개 검사 통과**. WAR가 만들어지면 같은 스크립트가 **WAR 안의 11개 JSP 및 Spring/MyBatis/MySQL 라이브러리 포함 여부까지 추가 검증**.
- Spring/MyBatis 실제 HTTP 검증을 확장: 관광정보 지역·유형(8종), 관광지 상세/주변, 회원가입·인증·프로필, 취향 영속성, 일정 CRUD, 타 사용자 접근 차단, 비밀번호 변경/재로그인, CSRF 누락 차단까지 실행되도록 `qa/tomcat-smoke.py` 업데이트.
- 기존 DB를 건드리지 않고 별도 테스트 환경에서 실행하도록 가짜 관광지 8종(`qa/fixtures/test-fixture.sql`) 추가. **실제 관광공사 데이터가 아니며 운영 DB에 적용하면 안 됨**.
- Linux Docker에서 **Maven 빌드 → MySQL 8.4 생성 → DDL·픽스처 → Tomcat 11 시작 → 실제 API/JSP 스모크 → 컨테이너 제거**를 수행하는 `qa/run-live-docker.sh`와 GitHub Actions 워크플로 추가.

## 2. 이 환경에서 직접 실행한 검증

| 검사 | 실제 결과 | 성격 |
|---|---|---|
| 기존 Java Service | PASS 27 | 실제 JDK 컴파일·호출, 메모리 Repository |
| 기존 Servlet HTTP 계약 | PASS 27 | 기존 Servlet을 테스트 스텁으로 실행 |
| 신규 MyBatis Repository | PASS 38 | 실제 Repository Java 코드 + 가짜 Mapper |
| 신규 Spring Controller | PASS 37 | 실제 Controller Java 코드 + 가짜 Spring/Servlet API |
| Mapper 구조 검사 | PASS 67 | XML 파싱, SQL Mapper 인터페이스 대응 |
| JSP/정적파일/POM 검사 | PASS 102 | 실제 파일 존재·POM 리소스 설정 (WAR 자체 미검증) |
| 브라우저 API 어댑터 | PASS | Node 테스트 |
| 브라우저 DB 어댑터 | PASS | Node 테스트 |
| 프런트 회귀 (`npm test`) | PASS | 기존 JS 테스트 |
| Java 최적화 엔진 (`algorithm-java/test.sh`) | PASS | Java 알고리즘 테스트 |

**참고:** 27+27+38+37+67+102는 서로 다른 범위의 검증 건수입니다. 이를 실제 서버에서 298개 기능이 성공한 것으로 해석하면 안 됩니다.

## 3. 실제 실행을 하지 못한 작업

이 작업 환경에는 Maven CLI, Docker, Tomcat 서버, MySQL 서버가 설치되어 있지 않고 Maven Central DNS 연결도 실패했습니다. 따라서 아래 항목은 **미실행**이며, PASS로 표시하지 않습니다.

- Maven의 Spring/MyBatis 의존성 다운로드 및 실제 `mvn clean package`
- Tomcat에서 `WebAppInitializer`, Spring Bean, DispatcherServlet 기동
- MyBatis XML SQL의 실 DB 동작 및 트랜잭션 커밋/롤백
- JSP 실제 렌더링과 관통 요구사항의 엔드투엔드 실행
- TourAPI / 카카오 API / Resend 외부 호출 (키 없음)

## 4. 실제 자동 통합 테스트 실행 방법

**Linux + Docker Engine 사용 가능 환경 (GitHub Actions의 Ubuntu 러너 포함):**

```bash
bash web-backend/qa/run-live-docker.sh
```

Docker 이미지와 Maven 의존성 다운로드에 인터넷 연결이 필요합니다. 스크립트는 `127.0.0.1:18080`만 호스트에 개방하고 MySQL은 Docker 내부 네트워크에서만 사용합니다. 기존 MySQL을 초기화하거나 실제 사용자 데이터를 변경하지 않습니다. 고정된 시험용 DB 비밀번호는 폐기되는 컨테이너에서만 사용합니다. 테스트가 끝나면 컨테이너와 네트워크를 정리합니다.

**GitHub Actions:** 저장소 루트에서 `.github/workflows/spring-mybatis-verification.yml`을 사용하여 `workflow_dispatch` 실행. 푸시/PR의 `web-backend` 변경에서도 자동 실행됩니다. 이 작업본에는 연결된 GitHub 저장소가 없어 실제 Actions 실행 여부는 검증하지 못했습니다.

**기존 Windows + STS + MySQL:**

```powershell
mvn -f web-backend/pom.xml clean package
python web-backend/qa/check-web-packaging.py
python web-backend/qa/tomcat-smoke.py --base-url http://localhost:8080/teum
```

이미 본인이 소유한 실습 DB에 연결하는 경우에는 `--expect-fixtures`를 사용하지 마세요. 테스트 도중 테스트 계정과 일정이 생성되므로 **반드시 폐기 가능한 테스트 DB에서만** 실행하십시오.

## 5. 명세서 대비 판정

- F101~F103: 소스상 기능 및 테스트 시나리오는 존재. **실제 공공데이터 50,915건과 새 MyBatis SQL 실행은 미검증**.
- F107~F108: Spring Controller 및 기존 도메인 로직은 오프라인 검증. **실제 MySQL 인증·세션·이메일 발송은 미검증**.
- F104: 기존 서비스 로직 및 Controller 검증. **MyBatis 트랜잭션의 실 DB 롤백은 미검증**.
- 클래스 다이어그램, 요구사항 추적표, 소스코드 준비. **실제 새 Spring 실행 화면 캡처는 미확보**.

## 6. 릴리스 중단 조건

실제 Docker 통합 검증 스크립트가 통과하기 전에는 **완전 구현/배포 가능**으로 표시하지 않습니다. 빌드 오류, SQL 오류 또는 JSP 404가 나오면 `docker logs`에 찍힌 실제 오류와 해당 클래스/Mapper를 근거로 수정해야 합니다.
