<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="ko"><head>
  <base href="<%= request.getContextPath() %>/">
  <script>window.__TEUM_BACKEND__=true; window.__TEUM_CONTEXT__='<%= request.getContextPath() %>';</script><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><meta name="theme-color" content="#fff8f2"><title>저장한 틈 — 틈</title><link rel="stylesheet" href="css/style.css"><link rel="stylesheet" href="css/pages/saved.css">  <link rel="stylesheet" href="css/taste-v13.css">
</head>
<body class="page"><header class="site-header"><div class="container header-inner"><a class="logo" href="index.html" aria-label="틈 홈">틈</a><div class="header-spacer"></div><a class="header-link" href="explore.html">여행지 둘러보기</a><a class="header-link" href="saved.html">저장한 틈</a><a class="my-pill" href="mypage.html" aria-label="마이 페이지">MY</a></div></header>
<main><section class="saved-hero"><div class="container"><p class="kicker">나의 여행 기록</p><h1>모아 둔 여행을<br>다시 꺼내 보세요.</h1><p class="section-copy">저장한 일정과 경로를 한곳에서 확인하세요.</p></div></section><section class="saved-section"><div class="container"><p class="saved-context" id="savedContext" aria-live="polite"></p><div class="saved-grid" id="savedGrid"></div><div class="saved-empty" id="savedEmpty" hidden><h2>아직 저장한 틈이 없어요.</h2><p>추천 일정 상세에서 마음에 드는 여행을 저장해 보세요.</p><a href="index.html">새 틈 찾기</a></div></div></section></main>
<footer class="footer"><div class="container footer-inner"><span>TEUM · 하루에 여행 하나쯤.</span><span>나만의 여행 일정</span></div></footer><script type="module" src="js/pages/savedPage.js"></script><script type="module" src="js/integration/headerAuth.js"></script>
</body></html>
