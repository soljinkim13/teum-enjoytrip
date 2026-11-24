package com.teum.spring.controller;

import com.teum.service.*;
import com.teum.spring.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
public class UserController {
    private final UserService users;
    private final PreferenceService preferences;
    private final AccountService accounts;
    public UserController(UserService users,PreferenceService preferences,AccountService accounts) {
        this.users=users;this.preferences=preferences;this.accounts=accounts;
    }
    @GetMapping
    public ResponseEntity<String> me(HttpServletRequest req) {
        return ApiSupport.json(200,users.get(ApiSupport.owner(req)).publicData());
    }
    @PatchMapping
    public ResponseEntity<String> update(HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);var data=ApiSupport.body(req);
        return ApiSupport.json(200,users.update(ApiSupport.owner(req),ApiSupport.field(data,"email"),ApiSupport.field(data,"nickname")).publicData());
    }
    @PatchMapping("/password")
    public ResponseEntity<String> password(HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);var data=ApiSupport.body(req);
        users.changePassword(ApiSupport.owner(req),ApiSupport.field(data,"currentPassword"),ApiSupport.field(data,"newPassword"));
        return ApiSupport.json(200,Map.of("ok",true));
    }
    @DeleteMapping
    public ResponseEntity<String> delete(HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);String id=ApiSupport.owner(req);var data=ApiSupport.body(req);
        accounts.deleteAccount(id,ApiSupport.field(data,"currentPassword"));
        HttpSession session=req.getSession(false);
        if(session!=null)session.invalidate();
        return ApiSupport.json(200,Map.of("ok",true));
    }
    @GetMapping("/preferences")
    public ResponseEntity<String> preferences(HttpServletRequest req) {
        String id=ApiSupport.owner(req);users.get(id);
        return ApiSupport.json(200,java.util.Collections.singletonMap("preference",preferences.get(id)));
    }
    @PostMapping("/preferences")
    public ResponseEntity<String> savePreferences(HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);String id=ApiSupport.owner(req);users.get(id);
        return ApiSupport.json(200,preferences.save(id,ApiSupport.body(req)));
    }
    @DeleteMapping("/preferences")
    public ResponseEntity<String> deletePreferences(HttpServletRequest req) {
        ApiSupport.requireCsrf(req);String id=ApiSupport.owner(req);users.get(id);
        preferences.delete(id);
        return ApiSupport.json(200,Map.of("ok",true));
    }
}
