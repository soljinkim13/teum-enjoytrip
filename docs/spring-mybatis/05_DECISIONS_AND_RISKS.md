# 05. 구현 의사결정 및 위험 관리

| ID | 의사결정 | 근거/영향 | 남은 위험 |
|---|---|---|---|
| D01 | Spring Boot 미도입, Spring Framework 7 / WAR | 명세의 Spring Framework와 기존 JSP·Tomcat 구조를 직접 활용 | STS/Tomcat 11 실제 초기화 필요 |
| D02 | MyBatis-Spring 4.1 | Spring 7 지원 라인 | Maven 호환 의존성 실제 해결 필요 |
| D03 | 기존 도메인 Service는 `@Bean` 등록 | 레거시 순수 Java 테스트 유지 | Spring Bean 순환 참조/중복 스캔 확인 |
| D04 | 기존 MySQL 스키마 유지 | 10개 테이블/기존 데이터의 회귀 위험 최소화 | 50,915건 등의 원본 데이터 ZIP 미포함 |
| D05 | 기존 URL·JSON 유지 | 프런트엔드 어댑터 변경 최소화 | Spring 404/405 응답 통합 테스트 |
| D06 | 외부 Proxy/Kakao/Algorithm Servlet 유지 | 외부 API 연계 구현과 보안 동작 보존 | '완전한 Spring화'는 후속 개선 |
| D07 | 인증 CSRF 헤더·세션 속성 유지 | JS 클라이언트와 충돌 예방 | 다중 탭 / SameSite / HTTPS 종합 검증 |
| D08 | `@Transactional`은 조합 쓰기에만 적용 | 트랜잭션 정합성 및 변경 범위 균형 | 운영 DB에서 롤백 테스트 필수 |

## 개선 우선순위

**P0 — 실기동 차단 항목**
- Maven 설치와 Java 21/Tomcat 11 호환 WAR 빌드.
- `SpringConfig` Bean 초기화, `@MapperScan`, SQL mapper 정상 바인딩.
- DB 필수 테이블과 관광지 원본 데이터 유무 확인.

**P1 — 필수 기능 시나리오**
- 검색 유형 8개, 회원가입/로그인/수정/탈퇴, 재설정 링크.
- 일정/취향 트랜잭션·FK·접근 제어.
- 브라우저 화면/JS API 호환.

**P2 — 비기능·품질**
- 현행 DriverManagerDataSource를 커넥션 풀(HikariCP 등)로 변경 가능. 실습에서는 우선 간단한 설정 사용.
- 비밀번호 재설정 전송 비동기/요청 제한, 서버 로그/오류 추적.
- 토큰 단일 사용 동시성, 수동 롤백·추적 테스트.
- CI에서 Maven 빌드+Mapper 통합 테스트 자동화.

**P3 — 선택 기능**
- Hotplace F105, 공지사항 F109/게시판 F110 또는 날씨 F111 등은 **필수 구현 완료 후** 추가 여부 결정.

## 원본 보존
- 업로드된 원본 ZIP에는 어떠한 수정도 하지 않았다.
- 새 소스와 설계 문서는 별도 작업 사본에 있다.
- 레거시 코드 일부(`ApiServlet`, JDBC 구현체 등)는 테스트 비교를 위해 소스에 남아 있지만 **Spring 런타임에서는 등록되지 않도록 처리**하였다.
