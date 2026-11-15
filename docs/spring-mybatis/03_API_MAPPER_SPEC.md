# 03. API / Mapper 상세 명세

## 공통 API 계약
- Content-Type: 응답 `application/json; charset=UTF-8`.
- 응답 캐시: `Cache-Control: no-store`.
- 변경 요청: 기존과 동일하게 `X-CSRF-Token` 헤더, `Origin` 검사를 요구한다.
- JSON 요청 한도: 900,000 bytes.
- 인증: 세션 속성 `teum.auth.userId`, CSRF 속성 `teum.auth.csrf`.
- 실패 형태: `{ "error": "...", "message": "..." }` (기존 구현과 동일한 주요 도메인 오류 코드).

## 모든 주요 HTTP 엔드포인트

| Method | URL | 담당 Controller | 성공 결과 |
|---|---|---|---|
| GET | `/` / `/{page}.html` | PageController | JSP View |
| GET | `/api/runtime-config` | RuntimeController | 실행 설정 JSON |
| GET | `/api/regions` | PlaceController | 지역 목록 |
| GET | `/api/regions/{sido}/subregions` | PlaceController | 시군구 목록 |
| GET | `/api/places` | PlaceController | 장소 JSON 배열 |
| GET | `/api/places/{contentId}` | PlaceController | 관광지 상세 |
| GET | `/api/auth/session` | AuthController | csrfToken, authenticated, user |
| POST | `/api/auth/register` | AuthController | 201 + 회원 공개 정보 |
| POST | `/api/auth/login` | AuthController | 사용자 공개 정보 |
| POST | `/api/auth/logout` | AuthController | ok:true |
| POST | `/api/auth/password-reset/request` | AuthController | 안내 메시지 |
| POST | `/api/auth/password-reset/confirm` | AuthController | ok:true |
| GET | `/api/users/me` | UserController | 회원 공개 정보 |
| PATCH | `/api/users/me` | UserController | 수정된 회원 정보 |
| PATCH | `/api/users/me/password` | UserController | ok:true |
| DELETE | `/api/users/me` | UserController | ok:true |
| GET | `/api/users/me/preferences` | UserController | preference |
| POST | `/api/users/me/preferences` | UserController | 저장된 preference |
| DELETE | `/api/users/me/preferences` | UserController | ok:true |
| GET | `/api/trips` | TripController | 일정 목록 |
| POST | `/api/trips` | TripController | 201 + 일정 |
| GET | `/api/trips/{id}` | TripController | 일정 상세 |
| PATCH | `/api/trips/{id}` | TripController | 수정 일정 |
| DELETE | `/api/trips/{id}` | TripController | ok:true |

### 외부 API 연계 (레거시 Servlet 유지)
- `GET /api/external/tour/*` TourAPI 프록시.
- `GET /api/kakao/*` Kakao 프록시.
- `GET /api/algorithm/health`, `POST /api/algorithm/optimize` Java 추천 엔진 중계.

## 주요 Mapper SQL 매핑

| Mapper XML | 메서드 | SQL | DB 테이블 |
|---|---|---|---|
| PlaceMapper | regions | SELECT 동적 시도/시군구 | sidos, guguns |
| PlaceMapper | detail | SELECT by content_id | attractions |
| PlaceMapper | search | SELECT 동적 WHERE·거리 HAVING·LIMIT | attractions |
| UserMapper | byId, byEmail | SELECT | users |
| UserMapper | insert, update, delete | INSERT/UPDATE/DELETE | users |
| TripMapper | list, find | SELECT by owner | trips |
| TripMapper | insert, update, delete, deleteByOwner | CRUD | trips |
| TripMapper | deleteStops, insertStop | DELETE/INSERT | trip_stops |
| PreferenceMapper | get, weights | SELECT | user_preferences, user_preference_categories |
| PreferenceMapper | upsert, deleteWeights, insertWeight, delete | UPSERT, DELETE, INSERT | user_preferences, user_preference_categories |
| ResetTokenMapper | put, validOwnerForUpdate, delete | INSERT, SELECT FOR UPDATE, DELETE | password_reset_tokens |

## 여행 테이블 트랜잭션 규칙
- 일정 생성: `INSERT trips` → 경유지 다중 `INSERT`, 모두 성공해야 커밋.
- 일정 수정: `UPDATE trips` → 기존 경유지 삭제 → 새 경유지 삽입, 중간 오류 시 전체 롤백.
- 취향 저장: 마스터 UPSERT → 카테고리 DELETE/INSERT, 중간 오류 시 롤백.
- 회원 탈퇴: 회원 삭제 및 후속 정리, 중간 오류 시 롤백.
- 토큰 확인: 잠금 조회 후 토큰 삭제 + 실제 비밀번호 업데이트 전체 트랜잭션.

## 관광지 검색 입력
- `areaCode`: 1~999, `sigunguCode`: 1~999, 구군 코드에는 시도 코드 필수.
- `contentTypeId`: 12, 14, 15, 25, 28, 32, 38, 39.
- `keyword`: 최대 100자.
- `page`: 기본 1, 최대 100000. `size`: 기본 20, 최대 100.
- `lat`: -90~90, `lng`: -180~180 반드시 함께 제공.
- `radius`: 기본 2,000m, 허용 1~20,000m.
- 주변 조회: 기존 Haversine(구면 거리) 식, 위도 bounding, 거리 오름차순.

## Mapper 구현 주의사항
- MyBatis SQL 변수는 `#{}`를 사용했다. `${}` 문자열 치환은 사용하지 않는다.
- Mapper XML은 `src/main/resources/mapper/*.xml`이며, `SpringConfig`에서 로드한다.
- JSON 컬럼인 `planner_input`, `plan_snapshot`은 기존 구조와 동일하게 JSON 문자열로 직렬화/역직렬화한다.
- `User` Java record는 XML `<constructor>`로 생성자 매핑한다.
- 기존 테이블의 FK 및 인덱스는 변경하지 않는다.
