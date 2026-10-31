<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="ko">
<head>
  <base href="<%= request.getContextPath() %>/">
  <script>window.__TEUM_BACKEND__=true; window.__TEUM_CONTEXT__='<%= request.getContextPath() %>';</script>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="theme-color" content="#fff8f2">
  <title>여행지 상세 — 틈</title>
  <link rel="stylesheet" href="css/style.css">
  <link rel="stylesheet" href="css/pages/explore.css">
  <link rel="stylesheet" href="css/taste-v13.css">
</head>
<body class="page place-page">
<header class="site-header">
  <div class="container header-inner">
    <a class="logo" href="index.html" aria-label="틈 홈">틈</a>
    <div class="header-spacer"></div>
    <a class="header-link" href="explore.html">여행지 둘러보기</a>
    <a class="header-link" href="login.html">로그인</a>
    <a class="my-pill" href="mypage.html" aria-label="마이 페이지">MY</a>
  </div>
</header>

<main class="place-main">
  <div class="container">
    <a class="back-link" href="explore.html">← 여행지 목록으로</a>

    <div class="place-state" id="place-state" role="status" aria-live="polite">
      <span class="state-spinner" aria-hidden="true"></span>
      <strong>여행지 정보를 불러오고 있어요.</strong>
    </div>

    <article class="place-detail" id="place-detail" hidden>
      <div class="place-hero-card">
        <div class="place-detail-photo" id="place-detail-photo"></div>
        <div class="place-postmark" aria-hidden="true">TEUM<br>KOREA</div>
      </div>

      <div class="place-detail-copy">
        <p class="place-type-label" id="place-type-label"></p>
        <h1 id="place-title"></h1>
        <p class="place-address" id="place-address"></p>

        <div class="place-meta" id="place-meta"></div>

        <div class="paper-rule"></div>

        <section class="place-info-section">
          <p class="kicker">Before you go</p>
          <h2>방문 전 확인</h2>
          <dl class="visit-info">
            <div>
              <dt>이용·영업 정보</dt>
              <dd id="place-open-time">운영시간 확인 필요</dd>
            </div>
            <div>
              <dt>휴무</dt>
              <dd id="place-rest-date">휴무일 확인 필요</dd>
            </div>
          </dl>
          <p class="unknown-notice">TourAPI에 확인 가능한 정보만 표시하며, 현재 영업 여부를 임의로 판단하지 않습니다.</p>
        </section>

        <section class="place-info-section" id="overview-section">
          <p class="kicker">About this place</p>
          <h2>이곳은 어떤 곳인가요?</h2>
          <p class="place-overview" id="place-overview"></p>
        </section>
      </div>
    </article>
  </div>
</main>

<footer class="explore-footer">
  <div class="container">관광정보 출처: 한국관광공사 TourAPI</div>
</footer>
<script type="module" src="js/pages/placePage.js"></script>
<script type="module" src="js/integration/headerAuth.js"></script>
<a class="photo-credit-link" href="assets/images/photos/credits.htm">사진 출처 및 이용 조건</a>
</body>
</html>
