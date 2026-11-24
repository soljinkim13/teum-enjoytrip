package com.teum.spring.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RuntimeController {
    @GetMapping("/api/runtime-config")
    public ResponseEntity<String> config(HttpServletRequest req) {
        Map<String,Object> data=new LinkedHashMap<>();
        data.put("backendMode",true);
        data.put("placeDataSource","database");
        data.put("storageMode","mybatis");
        data.put("kakaoApiProxyBaseUrl",req.getContextPath()+"/api/kakao");
        data.put("tourApiProxyBaseUrl",req.getContextPath()+"/api/external/tour");
        data.put("hasTourApiKey",System.getenv("TOUR_API_KEY")!=null&&!System.getenv("TOUR_API_KEY").isBlank());
        data.put("javaOptimizerEndpoint",req.getContextPath()+"/api/algorithm/optimize");
        data.put("hasKakaoRestApiKey",System.getenv("KAKAO_REST_API_KEY")!=null&&!System.getenv("KAKAO_REST_API_KEY").isBlank());
        data.put("kakaoJavaScriptKey",System.getenv().getOrDefault("KAKAO_JS_KEY",""));
        return ApiSupport.json(200,data);
    }
}
