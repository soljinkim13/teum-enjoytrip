package com.teum.controller;
import com.teum.util.Json;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.util.*;
@WebServlet("/api/runtime-config")
public final class RuntimeServlet extends HttpServlet {
  protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException{
    var data=new LinkedHashMap<String,Object>();data.put("backendMode",true);
    data.put("placeDataSource","database");data.put("storageMode",System.getenv().getOrDefault("TEUM_STORAGE","memory"));
    data.put("kakaoApiProxyBaseUrl",req.getContextPath()+"/api/kakao");
    data.put("tourApiProxyBaseUrl",req.getContextPath()+"/api/external/tour");
    data.put("hasTourApiKey",System.getenv("TOUR_API_KEY")!=null&&!System.getenv("TOUR_API_KEY").isBlank());
    data.put("javaOptimizerEndpoint",req.getContextPath()+"/api/algorithm/optimize");
    data.put("hasKakaoRestApiKey",System.getenv("KAKAO_REST_API_KEY")!=null&&!System.getenv("KAKAO_REST_API_KEY").isBlank());
    data.put("kakaoJavaScriptKey",System.getenv().getOrDefault("KAKAO_JS_KEY",""));
    res.setHeader("Cache-Control","no-store");res.setContentType("application/json; charset=UTF-8");res.getWriter().write(Json.stringify(data));
  }
}
