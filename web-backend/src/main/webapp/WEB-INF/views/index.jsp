<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="ko">
<head>
  <base href="<%= request.getContextPath() %>/">
  <script>window.__TEUM_BACKEND__=true; window.__TEUM_CONTEXT__='<%= request.getContextPath() %>';</script>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="theme-color" content="#fff8f2">
  <title>틈 — 하루에 여행 하나쯤</title>
  <link rel="stylesheet" href="css/style.css">
  <link rel="stylesheet" href="css/pages/planner.css">
  <link rel="stylesheet" href="css/taste-v13.css">
</head>
<body class="page">
<header class="site-header">
  <div class="container header-inner">
    <a class="logo" href="index.html" aria-label="틈 홈">틈</a>
    <div class="header-spacer"></div>
    <a class="header-link" href="explore.html">여행지 둘러보기</a>
    <a class="header-link" href="saved.html">저장한 틈</a>
    <a class="my-pill" href="mypage.html" aria-label="마이 페이지">MY</a>
  </div>
</header>

<main>
  <section class="hero">
    <div class="container hero-grid">
      <div class="hero-copy">
        <p class="kicker">하루에 여행 하나쯤</p>
        <h1>빈 하루에,<br>작은 여행을.</h1>
        <p class="lead">출발지와 돌아올 시간을 정해 보세요. 이동 시간까지 고려해 당신에게 맞는 여행 코스를 찾아드려요.</p>

        <form class="planner" id="plannerForm" aria-label="여행 조건" novalidate>
          <p class="planner-title">이번 여행은 어디에서 시작할까요?</p>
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
              <div><strong>출발지를 선택해 주세요</strong><span>GPS를 강제하지 않고 원하는 위치에서 시작할 수 있어요.</span></div>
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
            <p class="origin-help">주소 API가 응답하지 않아도 빠른 선택 또는 좌표 입력으로 계속 테스트할 수 있습니다.</p>
          </div>
          <p class="planner-status" id="plannerStatus" aria-live="polite"></p>
        </form>
      </div>

      <div class="hero-media">
        <img src="assets/images/teum-route-map.svg" alt="서울숲에서 연무장길을 거쳐 성수까지 이어지는 여행 경로 예시 지도">
        <div class="hero-photo-note"><span class="route-example-label">지도 예시 · 성수의 오후</span><strong>서울숲에서 골목까지</strong><span>14:00 출발 · 세 장소를 천천히 걷는 코스</span></div>
      </div>
    </div>
  </section>

  <section class="section">
    <div class="container">
      <div class="section-head">
        <div class="section-head-copy">
          <p class="kicker">여행을 고르는 방법</p>
          <h2 class="section-title">같은 하루, 서로 다른 여행</h2>
          <p class="section-copy">여유롭게 걷거나, 여러 곳을 둘러보거나. 시간을 쓰는 방식부터 골라 보세요.</p>
        </div>
        <p class="section-note">아래 일정은 화면을 보여주기 위한 예시입니다.</p>
      </div>
      <div class="postcard-grid" data-carousel>
        <article class="postcard" data-plan="slow"><a class="postcard-link" href="#plannerForm" data-home-sample><div class="postcard-photo"><img src="assets/images/photos/seoul-forest.webp" alt="성수 서울숲 입구 실제 사진"><span class="plan-badge">여유로운 코스</span><span class="postmark"></span></div><div class="postcard-body"><div class="postcard-topline"><p class="postcard-label">코스 예시</p></div><h3 class="postcard-title">성수에서 천천히<br>보내는 오후</h3><div class="postcard-area">서울 · 성동구 · 성수</div><div class="paper-rule"></div><div class="time-row"><div class="time-block"><span class="time-label">Start</span><span class="time-value">14:00</span></div><div class="time-arrow"><span>→</span></div><div class="time-block"><span class="time-label">Return</span><span class="time-value">18:42</span></div></div><div class="fact-row"><span class="fact">4시간 42분</span><span class="fact">교통 약 ₩3,100</span></div><div class="route-title">이동 동선</div><p class="route-preview">서울숲 → 늦은 점심 → 조용한 카페</p><div class="postcard-foot"><span>장소 3 · 이동 58분</span><span class="card-cta">일정 보기 →</span></div></div></a></article>
        <article class="postcard" data-plan="full"><a class="postcard-link" href="#plannerForm" data-home-sample><div class="postcard-photo"><img src="assets/images/photos/gyeongbokgung.webp" alt="종로 경복궁 실제 사진"><span class="plan-badge">촘촘한 코스</span><span class="postmark"></span></div><div class="postcard-body"><div class="postcard-topline"><p class="postcard-label">코스 예시</p></div><h3 class="postcard-title">종로를 가득 채우는<br>다섯 시간</h3><div class="postcard-area">서울 · 종로구</div><div class="paper-rule"></div><div class="time-row"><div class="time-block"><span class="time-label">Start</span><span class="time-value">14:00</span></div><div class="time-arrow"><span>→</span></div><div class="time-block"><span class="time-label">Return</span><span class="time-value">18:56</span></div></div><div class="fact-row"><span class="fact">4시간 56분</span><span class="fact">교통 약 ₩3,100</span></div><div class="route-title">이동 동선</div><p class="route-preview">전시 → 시장 → 궁 → 저녁 → 카페</p><div class="postcard-foot"><span>장소 5 · 이동 1시간 14분</span><span class="card-cta">일정 보기 →</span></div></div></a></article>
        <article class="postcard" data-plan="random"><a class="postcard-link" href="#plannerForm" data-home-sample><div class="postcard-photo"><img src="assets/images/photos/bukchon.webp" alt="북촌 한옥마을 실제 사진"><span class="plan-badge">발견하는 코스</span><span class="postmark"></span></div><div class="postcard-body"><div class="postcard-topline"><p class="postcard-label">코스 예시</p><span class="theme-tag">오래된 서울</span></div><h3 class="postcard-title">골목을 따라 만나는<br>오래된 서울</h3><div class="postcard-area">서울 · 북촌</div><div class="paper-rule"></div><div class="time-row"><div class="time-block"><span class="time-label">Start</span><span class="time-value">14:00</span></div><div class="time-arrow"><span>→</span></div><div class="time-block"><span class="time-label">Return</span><span class="time-value">18:47</span></div></div><div class="fact-row"><span class="fact">4시간 47분</span><span class="fact">교통 약 ₩3,100</span></div><div class="route-title">이동 동선</div><p class="route-preview">골목 → 로컬 음식 → 문화공간 → 찻집</p><div class="postcard-foot"><span>장소 4 · 이동 1시간 3분</span><span class="card-cta">일정 보기 →</span></div></div></a></article>
      </div>
      <div class="carousel-indicator" data-indicator aria-hidden="true"><span class="dot active"></span><span class="dot"></span><span class="dot"></span></div>
    </div>
  </section>

  <section class="section" id="explore">
    <div class="container discovery">
      <p class="kicker">여행지 둘러보기</p><h2 class="section-title">목적지가 정해지지 않았다면</h2><p class="section-copy">관광지와 음식점, 문화 공간을 먼저 둘러보세요. 한국관광공사 관광정보를 사용합니다.</p>
      <div class="category-row"><button class="category">자연</button><button class="category">음식</button><button class="category">문화</button><button class="category">행사</button><button class="category">코스</button><button class="category">쇼핑</button></div>
    </div>
  </section>
</main>
<footer class="footer"><div class="container footer-inner"><span>TEUM · 하루에 여행 하나쯤.</span><span>나만의 여행 일정</span></div></footer>
<script src="js/ui.js"></script>
<script type="module" src="js/pages/homePage.js"></script>
<script type="module" src="js/integration/headerAuth.js"></script>
<a class="photo-credit-link" href="assets/images/photos/credits.htm">사진 출처 및 이용 조건</a>
</body>
</html>
