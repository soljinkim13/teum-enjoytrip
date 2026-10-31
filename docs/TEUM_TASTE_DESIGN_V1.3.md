# TEUM × Taste Skill 적용 보고서 (v1.3)

## 출처와 적용 경계
- 원문: https://github.com/Leonxlnx/taste-skill
- 원문 기술명: `design-taste-frontend` (README / SKILL.md / `references/copy.md` / `references/app-screens.md` / `references/layout.md`, 2026-10-30 조회)
- 공식 스킬 패키지를 로컬에 설치하거나 원본 `draw.mjs`, `inspect.mjs`를 실행한 결과가 **아님**. GitHub 원문 가이드를 읽고 TEUM에 수동으로 적용했습니다. 컨테이너 네트워크 DNS 및 Chromium 접근 제한으로 원본 스크립트와 실 브라우저 렌더링은 검증할 수 없었습니다.
- 목업 PNG 5개는 실제 UI와 동일한 목표 디자인 토큰을 적용한 **정적 예상 시안**입니다. 실제 HTML을 촬영한 사진은 아닙니다.

## TEUM 고유 소재 / 디자인 논리
1. TEUM(틈) = 바쁜 일상에 작은 여행을 끼워 넣는 서비스
2. 출발지·출발시간·귀가시간이라는 제약이 입력의 중심
3. 당일 / 1박 2일 / 자차 / 대중교통의 분명한 선택
4. 추천 코스 3안(여유로운 / 촘촘한 / 발견)
5. 공공 관광정보 기반 장소 후보
6. 실제/예상 경로와 이동시간의 구분
7. 저장한 일정과 취향을 계정에 묶을 수 있는 구조
8. 개인화 설문 6단계
9. 일정은 여행지 이름보다 동선/소요시간이 중요
10. '틈'이라는 이름에 맞는 기록물/여행 지도 관점

**단일 콘셉트**: '하루의 틈을 여행 경로로 인쇄한 작은 여행 기록장'.

## 구현된 수정 범위
- HTML: `index.html` 핵심 카피, 여행 폼 한국어 라벨, 지도형 히어로, 예시임을 명시하는 메타 문구
- HTML: `onboarding.html` 카피, `result.html` 경로 진단 접기, `saved.html` 제목 개선
- CSS: `css/taste-v13.css` 추가, 모든 루트 HTML에 연결
- SVG: `assets/images/teum-route-map.svg` 추가 (정확한 실제 경로 지도가 **아닌** 설명용 추상 지도)
- CSS: 기존 디자인 토큰을 평평하고 단정한 레이아웃으로 오버라이드, 장식 배지/스탬프/그라디언트/그림자 최소화
- JS: 어떠한 인증, DB, API, 라우팅, 추천 로직도 변경하지 않음
- `assets/demo/screenshots/`: 실제 실행 화면. QA 샘플 사용 여부는 `docs/qa/QA_REPORT.md` 참조.

## 한국어 문장 / 가독성 정책
- headline 2줄 이내를 목표, 16px 중심 본문, 13px 이상 정보성 라벨
- `word-break:keep-all` 적용, 임의 한글 줄 분리 지양
- 영문 자격 없는 미세 레이블 축소; 행동 버튼은 의미 있는 한글 문구로 작성
- 서버 계산 진단 문자열은 `details` 내부에서 요청 시만 공개. 알고리즘 정보는 삭제하지 않음
- 지도 경로 예시는 예시로 명시, 실경로라고 주장하지 않음

## 확인 결과
- `npm test`: PASS (기존 JS 회귀검증)
- `bash algorithm-java/test.sh`: PASS (기존 Java 알고리즘 검증)
- CSS 및 대상 HTML, 신규 SVG / PNG 파일 존재 검사: PASS
- **실제 Chrome/Chromium 1440/768/390 렌더링 검수: NOT RUN / 환경 제한**
- **Tomcat·MySQL, TourAPI/Kakao 실제 연동 테스트: NOT RUN** (v1.2 백엔드 상태 유지)

## 사용자 최종 확정 전 남은 선택
- 실제 지역 지도 라이브러리 적용 여부 및 공공데이터 사진 라이선스
- 지도 예시가 아닌 실제 장소 데이터로 히어로 전환할지 여부
- 취향 항목의 이모지를 텍스트만으로 유지할지 여부
- 모바일 코스 비교 UX: 가로 스와이프 / 세로 목록
- 백엔드 저장 화면에서 여행 일정 내보내기 기능 필요 여부

## 명세 범위
F106 뉴스 크롤링, F109 공지사항, F110 공유게시판 제외 유지. 회원·저장 DB 확장 계획과 API 계약 유지.
