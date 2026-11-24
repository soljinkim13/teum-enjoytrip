package com.teum.spring.controller;

import com.teum.model.User;
import com.teum.service.PasswordResetService;
import com.teum.service.ServiceError;
import com.teum.service.UserService;
import com.teum.spring.service.PasswordResetFacade;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService users;
    private final PasswordResetService resets;
    private final PasswordResetFacade resetFacade;
    public AuthController(UserService users,PasswordResetService resets,PasswordResetFacade resetFacade) {
        this.users=users;this.resets=resets;this.resetFacade=resetFacade;
    }
    @GetMapping("/session")
    public ResponseEntity<String> session(HttpServletRequest req) {
        HttpSession session=req.getSession(true);
        String id=(String)session.getAttribute(ApiSupport.UID);
        User user=null;
        if(id!=null) {
            try { user=users.get(id); }
            catch(ServiceError e) { session.removeAttribute(ApiSupport.UID); }
        }
        return ApiSupport.json(200,Map.of("csrfToken",ApiSupport.token(session),
            "authenticated",user!=null,"user",user==null?Map.of():user.publicData()));
    }
    @PostMapping("/register")
    public ResponseEntity<String> register(HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);var data=ApiSupport.body(req);
        User user=users.register(ApiSupport.field(data,"email"),ApiSupport.field(data,"password"),ApiSupport.field(data,"nickname"));
        return ApiSupport.json(201,user.publicData());
    }
    @PostMapping("/login")
    public ResponseEntity<String> login(HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);var data=ApiSupport.body(req);
        User user=users.login(ApiSupport.field(data,"email"),ApiSupport.field(data,"password"));
        HttpSession session=req.getSession(true);
        req.changeSessionId();
        session.setAttribute(ApiSupport.UID,user.id());
        return ApiSupport.json(200,user.publicData());
    }
    @PostMapping("/logout")
    public ResponseEntity<String> logout(HttpServletRequest req) {
        ApiSupport.requireCsrf(req);
        HttpSession session=req.getSession(false);
        if(session!=null)session.invalidate();
        return ApiSupport.json(200,Map.of("ok",true));
    }
    @PostMapping("/password-reset/request")
    public ResponseEntity<String> resetRequest(HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);var data=ApiSupport.body(req);
        resets.request(ApiSupport.field(data,"email"));
        return ApiSupport.json(200,Map.of("message","가입된 계정이라면 비밀번호 재설정 안내 메일을 전송합니다."));
    }
    @PostMapping("/password-reset/confirm")
    public ResponseEntity<String> resetConfirm(HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);var data=ApiSupport.body(req);
        resetFacade.confirm(ApiSupport.field(data,"token"),ApiSupport.field(data,"newPassword"));
        return ApiSupport.json(200,Map.of("ok",true));
    }
}
