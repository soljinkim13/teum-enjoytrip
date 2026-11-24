import { confirmPasswordReset, initServerSession } from '../core/authStorage.js';
import { validatePassword } from '../features/auth/validation.js';
const params = new URLSearchParams(location.search);
const token = params.get('token');
// Remove the bearer token from browser history and outgoing referer immediately.
history.replaceState(null, '', location.pathname);
const form = document.querySelector('#reset-confirm-form');
const message = document.querySelector('#reset-confirm-status');
if (!token) { message.textContent = '재설정 링크가 올바르지 않습니다. 다시 발급해 주세요.';form.querySelector('button').disabled=true; }
else {
  await initServerSession();
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const password=document.querySelector('#new-password').value;
    const confirm=document.querySelector('#confirm-password').value;
    const invalid=validatePassword(password);
    if(invalid){message.textContent=invalid;return;}
    if(password!==confirm){message.textContent='두 비밀번호가 일치하지 않습니다.';return;}
    try{await confirmPasswordReset(token,password);message.textContent='비밀번호가 변경되었습니다. 로그인 화면으로 이동합니다.';
      form.querySelector('button').disabled=true;
      setTimeout(()=>{location.href='login.html';},900);
    }catch(error){message.textContent=error.message||'다시 시도해 주세요.';}
  });
}
