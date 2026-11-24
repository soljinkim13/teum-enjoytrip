package com.teum.controller;
import com.teum.util.Json;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
@WebServlet("/api/external/*")
public final class ProxyServlet extends HttpServlet {
  private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
  private static final Set<String> TOUR=Set.of("ldongCode2","areaBasedList2","locationBasedList2","detailCommon2","detailIntro2");
  private static final Set<String> PARAMS=Set.of("numOfRows","pageNo","lDongRegnCd","lDongSignguCd","lDongListYn","contentTypeId","arrange","mapX","mapY","radius","contentId","_type","MobileOS","MobileApp");
  private static void error(HttpServletResponse r,int code,String key)throws IOException{r.setStatus(code);r.setContentType("application/json; charset=UTF-8");r.getWriter().write(Json.stringify(Map.of("error",key)));}
  protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException{
    String part=Optional.ofNullable(req.getPathInfo()).orElse("");if(!part.startsWith("/tour/")){error(res,404,"NOT_FOUND");return;}
    String endpoint=part.substring(6);if(!TOUR.contains(endpoint)){error(res,400,"UNSUPPORTED_ENDPOINT");return;}
    String secret=System.getenv("TOUR_API_KEY");if(secret==null||secret.isBlank()){error(res,503,"TOUR_API_KEY_MISSING");return;}
    StringBuilder q=new StringBuilder("serviceKey=").append(URLEncoder.encode(secret,StandardCharsets.UTF_8));
    for(var entry:req.getParameterMap().entrySet()){
      if(!PARAMS.contains(entry.getKey())||entry.getValue().length==0)continue;
      String value=entry.getValue()[0];if(value.length()>100)continue;
      q.append('&').append(URLEncoder.encode(entry.getKey(),StandardCharsets.UTF_8)).append('=').append(URLEncoder.encode(value,StandardCharsets.UTF_8));
    }
    try{
      URI uri=URI.create("https://apis.data.go.kr/B551011/KorService2/"+endpoint+"?"+q);
      var request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8)).GET().header("Accept","application/json").build();
      var upstream=HTTP.send(request,HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      res.setStatus(upstream.statusCode());res.setHeader("Cache-Control","private, max-age=90");res.setContentType("application/json; charset=UTF-8");res.getWriter().write(upstream.body());
    }catch(InterruptedException e){Thread.currentThread().interrupt();error(res,502,"TOUR_UPSTREAM_INTERRUPTED");}
    catch(Exception e){log("Tour upstream unavailable",e);error(res,502,"TOUR_UPSTREAM_UNAVAILABLE");}
  }
}
