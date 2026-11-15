package com.teum.spring.controller;

import com.teum.service.ServiceError;
import com.teum.util.Json;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public final class ApiSupport {
    public static final String UID = "teum.auth.userId";
    public static final String CSRF = "teum.auth.csrf";
    private ApiSupport() {}

    public static String field(Map<String,Object> data,String key) {
        Object value=data.get(key);
        return value instanceof String str ? str : "";
    }
    public static String token(HttpSession session) {
        String value=(String)session.getAttribute(CSRF);
        if(value==null) {
            value=UUID.randomUUID()+"-"+UUID.randomUUID();
            session.setAttribute(CSRF,value);
        }
        return value;
    }
    public static String owner(HttpServletRequest req) {
        HttpSession session=req.getSession(false);
        String id=session==null?null:(String)session.getAttribute(UID);
        if(id==null)throw new ServiceError(401,"NOT_AUTHENTICATED","로그인이 필요합니다.");
        return id;
    }
    public static void requireCsrf(HttpServletRequest req) {
        HttpSession session=req.getSession(false);
        String expected=session==null?null:(String)session.getAttribute(CSRF);
        String actual=req.getHeader("X-CSRF-Token");
        if(expected==null||actual==null||!MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.UTF_8),actual.getBytes(StandardCharsets.UTF_8))) {
            throw new ServiceError(403,"CSRF_REQUIRED","세션 보안 토큰이 필요합니다. 페이지를 새로고침해 주세요.");
        }
        String origin=req.getHeader("Origin");
        if(origin!=null&&!origin.isBlank()) {
            String host=req.getScheme()+"://"+req.getServerName()+
                ((req.getServerPort()==80&&"http".equals(req.getScheme()))||
                 (req.getServerPort()==443&&"https".equals(req.getScheme())) ? "" : ":"+req.getServerPort());
            if(!origin.equals(host))throw new ServiceError(403,"BAD_ORIGIN","허용되지 않는 요청 출처입니다.");
        }
    }
    @SuppressWarnings("unchecked")
    public static Map<String,Object> body(HttpServletRequest req) throws IOException {
        String type=req.getContentType();
        if(type==null||!type.toLowerCase(Locale.ROOT).startsWith("application/json")) {
            throw new ServiceError(415,"JSON_REQUIRED","JSON 요청이 필요합니다.");
        }
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buffer=new byte[8192];int count;
        java.io.InputStream stream=req.getInputStream();
        while((count=stream.read(buffer))!=-1) {
            out.write(buffer,0,count);
            if(out.size()>900000)throw new ServiceError(413,"REQUEST_TOO_LARGE","요청 크기를 초과했습니다.");
        }
        Object data=Json.parse(out.toString(StandardCharsets.UTF_8));
        if(!(data instanceof Map<?,?> map))throw new ServiceError(400,"INVALID_JSON","JSON 객체를 입력해 주세요.");
        return (Map<String,Object>)map;
    }
    public static ResponseEntity<String> json(int status,Object payload) {
        return ResponseEntity.status(HttpStatusCode.valueOf(status))
            .header(HttpHeaders.CACHE_CONTROL,"no-store")
            .contentType(new MediaType("application","json",StandardCharsets.UTF_8))
            .body(Json.stringify(payload));
    }
}
