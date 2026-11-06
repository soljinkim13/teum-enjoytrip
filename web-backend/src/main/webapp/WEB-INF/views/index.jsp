<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="ko">
<head>
  <base href="<%= request.getContextPath() %>/">
  <script>window.__TEUM_BACKEND__=true; window.__TEUM_CONTEXT__='<%= request.getContextPath() %>';</script>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="theme-color" content="#dedad3">
  <title>틈 — 하루에 여행 하나쯤</title>
  <link rel="stylesheet" href="css/style.css">
  <link rel="stylesheet" href="css/pages/planner.css">
  <link rel="stylesheet" href="css/design.css">
</head>
<body class="page home-page">
<header class="site-header">
  <div class="container header-inner">
    <a class="logo" href="index.html" aria-label="틈 홈">틈</a>
    <span class="brand-note">하루에 여행 하나쯤</span><div class="header-spacer"></div>
    <a class="header-link" href="explore.html">여행지 둘러보기</a>
    <a class="header-link" href="saved.html">저장한 틈</a>
    <a class="my-pill" href="mypage.html" aria-label="마이 페이지">MY</a>
  </div>
</header>

<main class="home-stage">
  <div class="home-visual" aria-label="서울의 여행 풍경">
    <div class="home-photos">
      <img class="is-current" src="assets/images/photos/seoul-river.webp" alt="한강 너머로 보이는 여의도와 서울 하늘" width="1440" height="703" fetchpriority="high">
      <img src="assets/images/photos/bukchon.webp" alt="북촌 한옥마을의 지붕과 골목" width="1440" height="960" loading="lazy">
      <img src="assets/images/photos/gyeongbokgung.webp" alt="경복궁의 전각과 넓은 마당" width="1440" height="960" loading="lazy">
    </div>
    <div class="home-visual-caption"><span id="visualPlace">서울, 한강</span><span>가까운 곳에서 발견하는 하루</span></div>
  </div>
  <div class="home-reading">
    <section class="home-intro" aria-labelledby="home-title">
      <h1 id="home-title">하루의 틈을,<br>여행으로.</h1>
      <p class="home-lead">출발지와 귀가 시간을 알려주세요.<br>그 사이에 다녀올 나만의 여행 일정을 찾습니다.</p>
      <a class="home-jump" href="#plannerForm">내 일정 만들기</a>
      <form class="planner" data-ui id="plannerForm" aria-label="여행 조건" novalidate>
          <div class="time-window" aria-live="polite"><span>오늘의 여행 시간</span><strong id="timeWindow">5시간의 틈</strong></div>
          <div class="planner-grid">
            <div class="field">
              <span class="field-label">출발지</span>
              <button type="button" class="field-button" id="originField"><strong class="field-value" id="originLabel">출발지 선택</strong></button>
            </div>
            <label class="field"><span class="field-label">출발 시간</span><input id="startTime" type="time" value="14:00" required></label>
            <label class="field"><span class="field-label" id="returnFieldLabel">귀가 시간</span><input id="returnTime" type="time" value="19:00" required></label>
            <div class="field"><span class="field-label">숙박</span><strong class="field-value" id="stayLabel">숙박 없음</strong></div>
          </div>

          <p class="trip-mood-label">원하는 분위기</p>
          <div class="planner-options">
            <div class="segment" aria-label="여행 기간">
              <button type="button" class="segment-btn active" data-segment="trip-span" data-value="day">당일</button>
              <button type="button" class="segment-btn" data-segment="trip-span" data-value="overnight">1박2일</button>
            </div>
            <div class="segment" aria-label="이동 수단">
              <button type="button" class="segment-btn active" data-segment="transport" data-value="transit">대중교통</button>
              <button type="button" class="segment-btn" data-segment="transport" data-value="car">자차</button>
            </div>
            <button type="button" class="toggle" data-toggle="stay" aria-pressed="false" id="stayToggle">
              <span class="toggle-track"><span class="toggle-knob"></span></span><span id="stayToggleText">숙박 추천</span>
            </button>
            <button type="button" class="mood-chip" data-mood data-value="산책">산책</button>
            <button type="button" class="mood-chip" data-mood data-value="카페">카페</button>
            <button type="button" class="mood-chip" data-mood data-value="문화">문화</button>
            <button class="planner-submit" type="submit" id="plannerSubmit">여행 코스 찾기</button>
          </div>

          <div class="origin-picker" id="originPicker" aria-hidden="true">
            <div class="origin-picker-head">
              <div><strong>출발지를 선택해 주세요</strong><span>어디에서 출발할지 골라주세요.</span></div>
              <button type="button" class="origin-close" id="closeOriginPicker" aria-label="출발지 선택 닫기">×</button>
            </div>
            <div class="origin-choice-grid">
              <button type="button" class="origin-choice" id="useCurrentLocation"><strong>현재 위치 사용</strong><span>브라우저 GPS로 가져오기</span></button>
              <button type="button" class="origin-choice" data-focus-origin="search"><strong>지역 · 장소 검색</strong><span>광주, ACC, 서울시청 등</span></button>
              <button type="button" class="origin-choice" data-focus-origin="coords"><strong>좌표 직접 입력</strong><span>위도 · 경도를 알고 있을 때</span></button>
            </div>
            <div class="quick-origin-row" id="quickOrigins" aria-label="빠른 위치 선택"></div>
            <div class="origin-search-row">
              <label>지역 · 장소 검색<input type="text" id="manualAddress" placeholder="예: 광주 충장로, 국립아시아문화전당"></label>
              <button type="button" class="manual-primary" id="searchOrigin">검색해서 적용</button>
            </div>
            <div class="manual-origin-grid" id="coordinateInputs">
              <label>위도<input type="number" step="any" id="manualLat" placeholder="35.1466"></label>
              <label>경도<input type="number" step="any" id="manualLng" placeholder="126.9199"></label>
              <button type="button" class="manual-primary" id="applyCoordinates">좌표 적용</button>
            </div>
            <p class="origin-help">빠른 위치를 선택하거나 위도와 경도를 직접 입력할 수 있어요.</p>
          </div>
          <p class="planner-status" id="plannerStatus" aria-live="polite"></p>
        </form>
    </section>
    <section class="home-examples" aria-labelledby="examples-title">
      <h2 id="examples-title">이런 하루는 어때요</h2>
      <p class="home-section-copy">서울의 세 동네에서 떠올린 코스 예시입니다.<br>내 여행은 위에서 입력한 조건으로 새로 만들어요.</p>
      <article class="sample-route">
        <a href="#plannerForm" data-home-sample><img src="assets/images/photos/seoul-forest.webp" alt="서울숲 입구" width="1440" height="812" loading="lazy"><div class="sample-info"><h3>성수에서 천천히</h3><p>서울숲 · 늦은 점심 · 조용한 카페</p><div><span>14:00 — 18:42</span><span>4시간 42분</span></div></div></a>
      </article>
      <article class="sample-route">
        <a href="#plannerForm" data-home-sample><img src="assets/images/photos/gyeongbokgung.webp" alt="경복궁" width="1440" height="960" loading="lazy"><div class="sample-info"><h3>종로를 걷는 다섯 시간</h3><p>전시 · 시장 · 궁 · 저녁 · 카페</p><div><span>14:00 — 18:56</span><span>4시간 56분</span></div></div></a>
      </article>
      <article class="sample-route">
        <a href="#plannerForm" data-home-sample><img src="assets/images/photos/bukchon.webp" alt="북촌 한옥마을" width="1440" height="960" loading="lazy"><div class="sample-info"><h3>북촌, 골목의 속도로</h3><p>골목 · 로컬 음식 · 문화 공간 · 찻집</p><div><span>14:00 — 18:47</span><span>4시간 47분</span></div></div></a>
      </article>
    </section>
    <section class="home-discovery" id="explore" aria-labelledby="discovery-title">
      <h2 id="discovery-title">장소부터 골라도 좋아요</h2>
      <p class="home-section-copy">걷고 싶은 곳, 먹고 싶은 음식.<br>마음이 가는 여행지를 먼저 둘러보세요.</p>
      <div class="category-row"><button class="category">자연</button><button class="category">음식</button><button class="category">문화</button><button class="category">행사</button><button class="category">코스</button><button class="category">쇼핑</button></div>
    </section>
  </div>
</main>
<footer class="footer"><div class="container footer-inner"><span>TEUM · 하루에 여행 하나쯤.</span><span>나만의 여행 일정</span></div></footer>
<script src="js/ui.js"></script>
<script type="module" src="js/design.js"></script>
<script type="module" src="js/pages/homePage.js"></script>
<script type="module" src="js/integration/headerAuth.js"></script>
<a class="photo-credit-link" href="assets/images/photos/credits.htm">사진 출처 및 이용 조건</a>
</body>
</html>
