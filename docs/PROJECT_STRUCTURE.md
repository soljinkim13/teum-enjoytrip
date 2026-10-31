# 프로젝트 구조와 정리 내역

- 루트 HTML, `js/`, `css/`, `assets/`: Node 개발 서버와 WAR가 공유하는 프런트 원본.
- `algorithm-java/`: Java Beam Search + 2-opt 추천 엔진.
- `web-backend/src/main/java/`: Servlet, Service, Repository, 보안 코드.
- `web-backend/src/main/webapp/WEB-INF/views/`: UTF-8 JSP 뷰. 루트 HTML 수정 시 대응 JSP도 수정한다.
- `web-backend/src/main/resources/db/schema.sql`: MySQL 테이블 정의.
- `tests/`, `web-backend/qa/`: 회귀 테스트와 실제 Tomcat HTTP 검증.
- `assets/demo/`: README의 실행 GIF 두 개와 실제 브라우저 PNG.
- `docs/qa/`: 이번 QA 결과, 원시 검사 결과, 비밀값을 제거한 실행 로그.
- `docs/history/`: 이전 버전 QA 기록.

## 제거·통합

참조되지 않는 과거 화면 모음 `image.zip`, 정적 시안 `design-preview/`, 중간 DEV1 인수인계 문서, 깨진 파일명의 옛 시작 안내, 불필요한 `.gitkeep`을 제거했다. `#Uxxxx`로 남아 있던 알고리즘 문서 파일명은 한글로 복구했다.

백엔드 내부의 중복 `js/`, `css/`, `assets/images/` 원본을 제거했다. Maven WAR의 `webResources`가 프로젝트 루트 원본을 가져온다. README GIF는 인수인계 기준에 따라 루트와 백엔드 배포 자산 경로의 두 사본을 동일하게 유지한다. JSP는 실제 Servlet 뷰이므로 유지했다.

최종 ZIP에는 `.env.local`, API 키, `node_modules`, Maven `target`, Java `build`, 서버 설치 파일, 테스트 계정 DB를 넣지 않는다. 키 입력은 `.env.example`을 복사한 `.env.local`에서 수행한다.
