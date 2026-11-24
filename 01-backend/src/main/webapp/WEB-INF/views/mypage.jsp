<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="ko">
<head>
  <base href="<%= request.getContextPath() %>/">
  <script>window.__TEUM_BACKEND__=true; window.__TEUM_CONTEXT__='<%= request.getContextPath() %>';</script>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="theme-color" content="#dedad3">
  <title>마이페이지 — 틈</title>
  <link href="assets/vendor/bootstrap/bootstrap.min.css" rel="stylesheet">
  <link rel="stylesheet" href="css/style.css"><link rel="stylesheet" href="css/pages/auth.css">
  <link rel="stylesheet" href="css/design.css">
</head>
<body class="page auth-page" data-auth-page="mypage">
<header class="site-header"><div class="container header-inner"><a class="logo" href="index.html" aria-label="틈 홈">틈</a><div class="header-spacer"></div><a class="header-link" href="explore.html">여행지 둘러보기</a><button class="header-logout" id="header-logout" type="button">로그아웃</button><span class="my-pill">MY</span></div></header>
<main class="auth-main mypage-main"><div class="container"><h1 class="account-title">마이페이지</h1>
  <section class="auth-required" id="auth-required" hidden><p class="kicker">My teum</p><h2>로그인이 필요해요.</h2><p>회원 정보를 확인하려면 먼저 로그인해주세요.</p><a class="auth-primary inline" href="login.html?next=mypage">로그인하기 →</a></section>
  <div class="mypage-grid" id="mypage-content" hidden>
    <section class="profile-postcard"><p class="auth-card-label">MY POSTCARD</p><div class="profile-avatar" id="profile-avatar">T</div><h2 id="profile-name"></h2><p id="profile-email"></p><div class="profile-stamp">TEUM<br>MEMBER</div></section>
    <section class="auth-card profile-editor"><p class="auth-card-label">PROFILE</p><h2>회원정보</h2><form id="profile-form"><label class="auth-field">닉네임<input id="profile-nickname" type="text" required></label><label class="auth-field">이메일<input id="profile-email-input" type="email" required></label><p class="form-message" id="profile-message"></p><button class="auth-primary" type="submit">수정 저장</button></form><div class="account-actions"><button type="button" data-bs-toggle="modal" data-bs-target="#passwordModal">비밀번호 변경</button><button class="danger-link" type="button" data-bs-toggle="modal" data-bs-target="#deleteModal">회원 탈퇴</button></div></section>
    <section class="auth-card preference-editor"><p class="auth-card-label">TRAVEL TASTE</p><h2>여행 취향</h2><div id="preference-summary" class="preference-summary"><p>여행 취향을 불러오는 중입니다.</p></div></section>
  </div>
</div></main>
<div class="modal fade" id="passwordModal" tabindex="-1" aria-hidden="true"><div class="modal-dialog modal-dialog-centered"><div class="modal-content teum-modal"><div class="modal-header"><h2 class="modal-title fs-5">비밀번호 변경</h2><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div><div class="modal-body"><form id="mypage-password-form"><label class="auth-field">현재 비밀번호<input id="mypage-password-current" type="password" autocomplete="current-password" required></label><label class="auth-field">새 비밀번호<input id="mypage-password" type="password" minlength="8" required></label><label class="auth-field">새 비밀번호 확인<input id="mypage-password-confirm" type="password" minlength="8" required></label><p class="form-message" id="mypage-password-message"></p><button class="auth-primary" type="submit">변경하기</button></form></div></div></div></div>
<div class="modal fade" id="deleteModal" tabindex="-1" aria-hidden="true"><div class="modal-dialog modal-dialog-centered"><div class="modal-content teum-modal"><div class="modal-header"><h2 class="modal-title fs-5">정말 탈퇴할까요?</h2><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div><div class="modal-body"><p class="modal-note">회원 계정과 서버에 저장된 여행 일정이 삭제됩니다. 비밀번호를 입력해 확인해 주세요.</p><label class="auth-field">현재 비밀번호<input id="delete-current-password" type="password" autocomplete="current-password" required></label><button class="auth-danger" type="button" id="confirm-delete">회원 탈퇴하기</button></div></div></div></div>
<div class="toast-container position-fixed bottom-0 end-0 p-3"><div id="auth-toast" class="toast" role="status"><div class="toast-body"></div></div></div>
<script src="assets/vendor/bootstrap/bootstrap.bundle.min.js"></script><script type="module" src="js/pages/authPage.js"></script>
</body></html>
