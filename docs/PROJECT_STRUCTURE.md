> **Spring MVC/MyBatis 전환 알림 (2026-11-13):** 아래 문서는 기존 Servlet/JDBC 실행 이력과 데이터베이스 참고 설명을 포함합니다. 새로운 구성 및 실행 기준은 [`spring-mybatis/00_START_HERE.md`](spring-mybatis/00_START_HERE.md)와 [`../web-backend/README.md`](../web-backend/README.md)를 우선합니다.

# 프로젝트 구조

| 경로 | 역할 |
|---|---|
| `web-backend/src/main/java/com/teum/controller/` | HTTP 요청과 응답 |
| `web-backend/src/main/java/com/teum/service/` | 입력 검증·업무 규칙 |
| `web-backend/src/main/java/com/teum/repository/jdbc/` | MySQL SQL 실행 |
| `web-backend/src/main/java/com/teum/repository/memory/` | DB 없이 수행하는 서비스 테스트 |
| `web-backend/src/main/webapp/WEB-INF/views/` | Servlet이 전달하는 JSP 화면 |
| `web-backend/src/main/resources/db/schema.sql` | 테이블·키·제약조건·인덱스 |
| `js/`, `css/`, `assets/` | 루트 HTML과 WAR가 공유하는 화면 자산 |
| `algorithm-java/` | 별도 Java 추천 서버 |
| `scripts/` | 실행·초기화·검증 스크립트 |
| `tests/`, `web-backend/src/test/`, `web-backend/qa/` | 자동 테스트 |

루트 HTML은 Node 데모용이며 JSP는 실제 Tomcat 화면이다. 둘의 화면 구조를 변경할 때에는 대응 파일을 함께 수정한다. Maven과 대체 WAR 빌더는 루트의 공통 JavaScript·CSS·이미지를 WAR에 포함한다.

환경 설정은 `.env.local`에 보관한다. 빌드 결과와 테스트 출력은 `web-backend/target/` 또는 `algorithm-java/build/`에 생성되며 Git에서 제외된다.

[실행 안내](../README.md) · [DB 구조와 ERD](DATABASE.md)
