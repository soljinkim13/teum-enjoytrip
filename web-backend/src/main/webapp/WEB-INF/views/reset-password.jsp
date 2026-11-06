<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="ko"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="no-referrer">
<base href="<%= request.getContextPath() %>/">
<script>window.__TEUM_BACKEND__=true;window.__TEUM_CONTEXT__='<%= request.getContextPath() %>';</script>
<title>비밀번호 재설정 — 틈</title>
<link rel="stylesheet" href="css/style.css"><link rel="stylesheet" href="css/pages/auth.css">
</head><body class="page auth-page">
<header class="site-header"><div class="container header-inner"><a class="logo" href="index.html">틈</a><div class="header-spacer"></div><a class="header-link" href="saved.html">저장한 틈</a></div></header>
<main class="auth-main"><div class="container auth-layout"><section class="auth-copy"><p class="kicker">Account recovery</p><h1>비밀번호를<br>다시 설정하세요.</h1><p>메일로 받은 링크는 한 번만 사용할 수 있습니다.</p></section>
<section class="auth-card"><h2>새 비밀번호</h2><form id="reset-confirm-form">
<label class="auth-field">새 비밀번호<input id="new-password" type="password" minlength="8" autocomplete="new-password" required></label>
<label class="auth-field">비밀번호 확인<input id="confirm-password" type="password" minlength="8" autocomplete="new-password" required></label>
<p class="form-message" id="reset-confirm-status" role="status"></p>
<button class="auth-primary" type="submit">비밀번호 변경</button></form>
</section></div></main>
<script type="module" src="js/pages/resetPasswordPage.js"></script>
</body></html>
