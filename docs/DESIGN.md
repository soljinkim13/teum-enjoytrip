# TEUM 디자인 개편

2026-11-06. `design-taste-frontend`와 `design-writing-studio`를 적용했다. 기존 Vanilla JavaScript·Servlet/JSP·MySQL 구조를 유지했다.

## 방향

선택한 방향은 **The split stage**, seed **1106**이다. 스크롤하는 일정 입력·여행 예시 옆에 서울의 실제 풍경을 고정한다. 회색 종이색과 짙은 글자, 행동을 나타내는 청록색을 사용한다. 한국어는 로컬에 포함한 Pretendard 가변 글꼴로 표시한다.

아이디어: **출발과 귀가 사이의 ‘틈’을 여행 시간으로 보여주고, 그 시간으로 만든 여행을 옆의 풍경과 함께 읽는다.** 실제 시작·귀가 시각과 당일/1박2일 선택에 따라 여행 시간이 바뀐다.

초기 배정의 줄무늬 장식은 TEUM에 해당하는 실물 소재가 없어 `Menu column, sticky photograph`로 한 번 다시 선택했다. 붉은색 계열은 오류 상태와 혼동되어 `Putty and black`으로 한 번 다시 선택했다. 한글을 지원하지 않는 초기 서체 조합 대신 기존 한국어 산세리프 방향을 유지했다. 앱 화면은 같은 색상·글꼴을 공유하는 `Editorial greeting` 방향을 적용했다.

## 화면별 역할

| 화면 | 먼저 해결할 일 | 구성 |
|---|---|---|
| 메인 | 주어진 시간 안에 여행 만들기 | 고정 사진과 일정 입력, 실제 시간 표시 |
| 여행지 탐색 | 지역·유형에 맞는 장소 찾기 | 시도·시군구 필터, 유형 선택, 사진 중심 목록 |
| 로그인·가입 | 계정으로 여행 기록 이어가기 | 설명·사진과 입력 영역 분리 |
| 취향 설문 | 추천에 쓸 여행 취향 설정 | 질문과 선택 영역, 단계 진행 상태 |
| 마이페이지 | 계정·여행 취향 확인 및 수정 | 회원 요약, 회원정보 폼, 취향 요약 |
| 결과·저장·상세 | 코스 비교, 저장한 일정 확인 | 기존 데이터 구조를 유지하는 공통 색상·글꼴·컴포넌트 |

모바일 메인은 사진 뒤에 설명과 일정 입력을 배치하고, 첫 화면에서 입력 영역으로 이동하는 링크를 제공한다. 가로 카드 잘림 대신 세로 목록을 사용한다. 키보드 포커스와 선택 버튼의 `aria-pressed`, 모션 감소 설정을 지원한다.

## 구현

- `css/design.css`: 공통 토큰, 메인 구성, 화면별 스타일, 1100/767/360px 반응형.
- `js/design.js`: 입력 시각에 따른 여행 시간 표시, 사진 교차 전환, 섹션 등장.
- 루트 HTML과 `WEB-INF/views`의 JSP에 같은 스타일을 적용했다.
- 기존 입력 ID·요청 경로·회원·취향·일정 API와 추천 알고리즘을 유지했다.
- 기반 `css/style.css`는 수정하지 않았고 이전 `taste-v13.css`도 원본으로 보존했다.

## 검증

| 대상 | 환경 | 결과 |
|---|---|---|
| 메인 | 실제 Tomcat WAR, 1440/768/390px | 검사 실패 0개, 경고 3개 |
| DB 음식점 목록 | 실제 MySQL + Tomcat, 1440/768/390px | 실패 0개, 경고 0개 |
| 로그인 | 실제 HTML, 1440/768/390px | 실패 0개, 경고 0개 |
| 마이페이지 | 로그인 상태를 넣은 격리된 HTML, 1440/768/390px | 실패 0개, 경고 0개 |
| 취향 설문 | 로그인 상태를 넣은 격리된 HTML, 1440/768/390px | 실패 0개, 경고 2개 |
| 저장 화면 | 로그인 상태를 넣은 격리된 HTML의 빈 상태 | 실패 0개, 경고 0개 |
| 실제 브라우저 | Tomcat + MySQL | 시간 변경·당일/1박2일·출발지 선택·로그인·취향 복원 확인 |
| 회귀 | `npm run check`, DB 프런트 어댑터 | 통과 |
| 실제 DB | JDBC 통합 34개, HTTP 스모크 16개 | 통과 |

인증된 화면의 해상도별 자동 검사는 테스트 HTML로 수행했다. 실제 서버 로그인과 취향 복원은 별도로 브라우저에서 확인했다. 모든 결과·상세 데이터 조합과 외부 경로 API 성공을 이번 디자인 작업에서 검증한 것은 아니다.

남은 경고의 판단:

- 메인의 비디오 부재: 현재 서비스 장소와 일치하는 영상이 없으므로 사진 교차 전환과 느린 확대를 사용했다. 기존 시연 GIF를 실제 여행 풍경으로 대체하지 않았다.
- 메인의 여백 차이: 검사기는 사진 영역보다 읽는 영역의 내부 글자 위치를 측정한다. 실제 외곽 프레임은 좌우 16px이며 읽는 영역에만 가독성을 위한 내부 여백을 둔다.
- 메인의 움직임 수: 측정된 13개를 유지한다. 일정 입력 서비스이므로 움직임을 늘리기 위해 반복 장식을 추가하지 않았다.
- 설문의 빈 공간: 선택 단계의 문항 길이가 달라도 탐색 버튼 위치가 크게 바뀌지 않게 최소 높이를 유지한다.
- 설문의 강한 테두리: 선택 카드가 실제 입력 컨트롤이며 선택 여부를 표시하는 테두리다. 반복 장식 패널과 구분한다.

## 렌더링 평가

ROUND 1

- Seen in one second: 지도 일러스트와 비슷한 크기의 입력·카드 묶음.
- Idea: 여행 지도와 엽서. 현재 작업의 시간 제약은 시각적으로 약함.
- Live thing: 기존 일정 입력.
- Layout words by section: hero=split / examples=three cards / discovery=panel.
- Scores: design 6.0 · usability 7.0 · creativity 5.5 · content 7.0 → overall 6.0 (실패 항목에 따른 상한).
- Top three problems: 모바일 가로 카드의 잘림, 작은 부가 문구, 실제 사진보다 큰 추상 지도.

ROUND 2

- Seen in one second: 큰 서울 사진과 시간 입력.
- Idea: 하루의 틈을 실제 여행 시간으로 읽는다.
- Live thing: 5시간의 틈 표시.
- Layout words by section: hero=sticky split / examples=photo stories / discovery=filled choices.
- Scores: design 7.5 · usability 7.0 · creativity 7.0 · content 8.0 → overall 7.3.
- Top three problems: 모바일의 첫 행동이 아래에 있음, 이전 폼의 장식 선·서체가 남음, 마이페이지 제목의 조건부 중복.

ROUND 3

- Seen in one second: 사진과 ‘하루의 틈을, 여행으로.’
- Idea: 출발과 귀가 사이의 시간이 여행의 분량이 된다.
- Live thing: 실제 입력으로 바뀌는 여행 시간, 기존 추천·탐색·저장 흐름.
- Layout words by section: hero=sticky split / examples=sequential photographs / discovery=filled choices.
- Scores: design 8.0 · usability 8.0 · creativity 7.0 · content 8.0 → overall 7.8.
- Caps applied: 사진 중심 분할 구성 자체는 다른 여행 서비스도 사용할 수 있어 창의성은 7점으로 제한.
- Top three remaining limits: 태블릿에서는 입력 열이 좁음, 풍경에 해당하는 영상 없음, 외부 API의 이미지 품질·최신성은 공급 데이터에 따름.

## 이미지·글꼴 출처

새로 만든 가짜 여행 사진은 없다. 다음은 기존 프로젝트의 이미지이며 화면 하단의 ‘사진 출처 및 이용 조건’에서 원본·저자·라이선스를 확인할 수 있다.

| 사용 이미지 | 저자 | 라이선스 | 원본 |
|---|---|---|---|
| 한강과 서울 풍경 | USAGI_POST | CC0 | [Han River Seoul skyline](https://commons.wikimedia.org/wiki/File:Han_River_Seoul_skyline_Pixabay_1214950.jpg) |
| 서울숲 입구 | Christian Bolz | CC BY-SA 4.0 | [Seoul Forest](https://commons.wikimedia.org/wiki/File:Seoul_Forest_%EC%84%9C%EC%9A%B8%EC%88%B2.jpg) |
| 경복궁 | Goodbye4ever | CC BY-SA 4.0 | [Gyeongbokgung](https://commons.wikimedia.org/wiki/File:Gyeongbokgung(palace).jpg) |
| 북촌 한옥마을 | Bgag | CC0 | [Bukchon Hanok Village](https://commons.wikimedia.org/wiki/File:Bukchon_Hanok_Village_01.jpg) |

파일의 기존 WebP 변환·리사이즈 상태를 유지했고 CSS 크롭을 적용했다. 사진 표기와 원본 정보는 `assets/images/photos/credits.json`, `credits.htm`에 있다.

글꼴: [Pretendard 공식 저장소](https://github.com/orioncactus/pretendard), Kil Hyung-jin, SIL Open Font License 1.1. 원본 폰트와 라이선스를 `assets/vendor/fonts`에 포함했다. 외부 CDN 요청 없이 로컬에서 제공한다.

메인의 세 여행 코스와 소요 시간은 명시된 예시이며 실제 추천 결과나 실시간 경로 검증 수치로 표시하지 않는다. 테스트 화면의 `preview@example.invalid` 회원은 자동 검사용이며 WAR에 포함하지 않는다.

## 미리보기

- [현재 실행 화면](http://127.0.0.1:18080/teum/index.html)
- [데스크톱](design-desktop.jpg) · [태블릿](design-tablet.jpg) · [모바일](design-mobile.jpg)
- [실행·DB 안내](DATABASE.md)
