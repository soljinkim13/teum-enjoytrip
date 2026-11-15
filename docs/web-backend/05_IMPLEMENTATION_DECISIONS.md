> **이전 버전 참고 자료 (이전 구현 판단 기록)** — 2026-11-13 Spring MVC/MyBatis 전환 이후의 구현·검증 기준은 [`../spring-mybatis/00_START_HERE.md`](../spring-mybatis/00_START_HERE.md)와 해당 하위 문서입니다. 아래 내용은 변경 전 기록으로 보존합니다.

# v1.1 구현 결정 및 보류 사항

- 기존 `js/core/authStorage.js`와 `tripStorage.js`의 **브라우저 데모 API를 제거하지 않고** 서버 모드 어댑터를 추가함. 테스트 및 기존 UI 회귀가 가능함.
- 서버 모드에서 회원정보는 세션 및 Repository, 회원의 여행 일정은 `/api/trips` 사용. 비회원 여행 임시 저장은 LocalStorage 유지.
- 기존 로그인 이메일 기반 무인증 비밀번호 재설정 데모를 Servlet 모드에서 비활성화하고, 이메일 전송 기반 일회용 토큰 방식으로 대체함. 발송하려면 RESEND_API_KEY / TEUM_FROM_EMAIL / TEUM_PUBLIC_BASE_URL 설정이 필요함.
- 기존 `algorithm-java` 최적화 코드는 보존하고 `/api/algorithm` 프록시를 추가. 정해진 서비스 포트 이외의 주소로 전달하지 않음.
- 외부 공공데이터 API 키는 `TOUR_API_KEY`로만 사용하며 브라우저 `keys.local.js` 사용을 서버 모드에서 중단함.
- JSP는 기존 디자인의 점진적 개선 (한국어 어절 단위, 작은 라벨 가독성, 예시 구분)으로 범위를 한정. 새로운 전체 브랜드 리디자인은 별도 확정 전까지 보류함.
- 실 DB는 사용자가 차후 구성할 수 있도록 DDL, Repository, 환경변수 선택 구조를 제공함. `memory` 모드는 안전한 영속 저장소가 아님.
