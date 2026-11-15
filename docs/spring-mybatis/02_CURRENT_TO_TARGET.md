# 02. 현재 구조 → 목표 구조

## 변경 전 (원본 ZIP)
```mermaid
flowchart TD
  U[Browser / JSP / JS] --> S[ApiServlet + PageServlet]
  S --> G[Services.java singleton]
  G --> B[User / Place / Trip / Preference Services]
  B --> R[JDBC Repositories]
  R --> D[(MySQL)]
  S --> E[External Proxy Servlets]
```

## 변경 후 (작업본)
```mermaid
flowchart TD
  U[Browser / JSP / JS] --> C[Spring MVC Controllers]
  C --> B[Spring Bean Services]
  B --> I[Repository Interfaces]
  I --> MR[MyBatis Repository implementations]
  MR --> M[MyBatis Mapper interfaces + XML]
  M --> D[(MySQL existing 10 tables)]
  U --> E[Existing external API proxy Servlets]
  C --> A[Session / CSRF + Error contract]
```

## 클래스별 수정 설계

| 기존 | 새 구현 | 변경 전략 |
|---|---|---|
| `ApiServlet.java` (`@WebServlet("/api/*")`) | `PlaceController`, `AuthController`, `UserController`, `TripController` | Servlet 자동 등록을 제거하고 새 REST 경로로 이전. 원본 클래스는 테스트 비교에만 남김 |
| `PageServlet.java` (`*.html`) | `PageController` + `InternalResourceViewResolver` | JSP 뷰 경로 및 `.html` URL 유지 |
| `RuntimeServlet.java` (`/api/runtime-config`) | `RuntimeController` | 스토리지 모드 `mybatis` 응답 |
| `Services.java` 정적 싱글턴 | `SpringConfig`의 `@Bean` 등록 | 기존 서비스 인스턴스를 Spring이 주입 |
| `JdbcPlaceRepository.java` | `MyBatisPlaceRepository` + `PlaceMapper` | 동적 SQL을 XML로 이동. `PlaceRepository` 인터페이스 도입 |
| `JdbcUserRepository.java` | `MyBatisUserRepository` + `UserMapper` | 중복 이메일 예외 호환 |
| `JdbcTripRepository.java` | `MyBatisTripRepository` + `TripMapper` | 일정·경유지 쓰기를 단일 트랜잭션 처리 |
| `JdbcPreferenceRepository.java` | `MyBatisPreferenceRepository` + `PreferenceMapper` | 사용자 취향·카테고리 가중치 트랜잭션 |
| `JdbcResetTokenRepository.java` | `MyBatisResetTokenRepository` + `ResetTokenMapper` | `FOR UPDATE` 사용해 단일 사용 토큰 처리 |
| `ProxyServlet`, `KakaoServlet`, `AlgorithmServlet` | 현재 Servlet 유지 | 외부 API 연결 동작 보존; 핵심 과제 전환 이후 별도 Spring 이전 후보 |
| `SecurityFilter` | 기존 Servlet Filter 유지 | 보안 헤더와 WEB-INF 차단 동작 보존 |

## 왜 `@Service`를 기존 Service 클래스에 직접 추가하지 않았는가?
- `UserService`, `TripService` 등의 도메인 검증은 이미 프레임워크를 모르는 순수 Java 서비스이다.
- 원본의 의존성 없는 테스트(`test-core.sh`)를 계속 실행할 수 있도록, 이 서비스들은 `SpringConfig`의 `@Bean`으로 등록하였다.
- 새로운 작업 조합인 `AccountService`, `PasswordResetFacade`는 `@Service`와 `@Transactional`을 직접 사용하였다.
- `@Repository`는 MyBatis 구현체, `@Mapper`는 SQL 인터페이스, `@Controller`/`@RestController`는 HTTP 계층에 적용했다.

## 데이터베이스 유지 원칙
현재 `schema.sql`의 10개 테이블을 전환 과정에서 변경하지 않는다.
- 관광정보: `sidos`, `guguns`, `contenttypes`, `attractions`.
- 회원/재설정: `users`, `password_reset_tokens`.
- 개인화: `user_preferences`, `user_preference_categories`.
- 여행: `trips`, `trip_stops`.

`trip_stops`는 `trips`의 `plan_snapshot` JSON에서 재생성되는 검색용 저장 테이블이다. 일정 수정 시 `UPDATE trips` + `DELETE trip_stops` + `INSERT trip_stops`를 하나의 트랜잭션에 포함한다.

## 예시 시퀀스: 여행 일정 생성
```mermaid
sequenceDiagram
  participant B as Browser
  participant C as TripController
  participant S as TripService
  participant R as MyBatisTripRepository
  participant M as TripMapper XML
  participant DB as MySQL
  B->>C: POST /api/trips + X-CSRF-Token
  C->>C: CSRF / 세션 / JSON 검사
  C->>S: create(userId, body)
  S->>S: 일정 검증
  S->>R: insert(trip)
  Note over R,DB: @Transactional
  R->>M: INSERT trips
  M->>DB: insert
  R->>M: INSERT trip_stops (반복)
  M->>DB: insert
  R-->>C: 정상 반환 시 commit
  C-->>B: 201 + 기존 Trip JSON
```

## 경로 충돌 예방
- 구형 `ApiServlet`과 `PageServlet`, `RuntimeServlet`은 자바 소스로는 유지되지만 `@WebServlet`을 제거하여 배포 시 자동 등록되지 않는다.
- Spring `DispatcherServlet`은 `/`에 등록한다.
- 서로 다른 서블릿 URL 패턴(`/api/kakao/*`, `/api/external/*`, `/api/algorithm/*`)은 기존 서블릿이 그대로 담당한다.
- `SecurityFilter`는 `/*` 매핑으로 계속 적용한다.
