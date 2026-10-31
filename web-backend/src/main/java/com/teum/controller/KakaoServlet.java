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
@WebServlet("/api/kakao/*")
public final class KakaoServlet extends HttpServlet {
  private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
  private static final Map<String,String> TARGETS=Map.of(
    "/geocode","https://dapi.kakao.com/v2/local/search/address.json",
    "/keyword","https://dapi.kakao.com/v2/local/search/keyword.json",
    "/reverse-geocode","https://dapi.kakao.com/v2/local/geo/coord2address.json",
    "/transit","https://dapi.kakao.com/v2/routing/publictraffic",
    "/walk","https://dapi.kakao.com/v2/routing/walk",
    "/car","https://apis-navi.kakaomobility.com/v1/directions"
  );
  private static final Map<String,Set<String>> ALLOWED=Map.of(
    "/geocode",Set.of("query"),"/keyword",Set.of("query","x","y","radius"),"/reverse-geocode",Set.of("x","y","input_coord"),
    "/transit",Set.of("start_x","start_y","end_x","end_y","input_coord"),
    "/walk",Set.of("start_x","start_y","end_x","end_y","input_coord"),"/car",Set.of("origin","destination","priority","summary")
  );
  private static void fail(HttpServletResponse r,int code,String key)throws IOException{r.setStatus(code);r.setContentType("application/json; charset=UTF-8");r.getWriter().write(Json.stringify(Map.of("error",key)));}
  protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException{
    String path=req.getPathInfo();if(!TARGETS.containsKey(path)){fail(res,404,"NOT_FOUND");return;}
    String key=System.getenv("KAKAO_REST_API_KEY");if(key==null||key.isBlank()){fail(res,503,"KAKAO_REST_API_KEY_MISSING");return;}
    StringJoiner query=new StringJoiner("&");for(var entry:req.getParameterMap().entrySet()){
      if(!ALLOWED.get(path).contains(entry.getKey())||entry.getValue().length==0)continue;
      String val=entry.getValue()[0];if(val.length()>256)continue;
      query.add(URLEncoder.encode(entry.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(val,StandardCharsets.UTF_8));
    }
    String url=TARGETS.get(path)+(query.length()==0?"":"?"+query);
    try{var request=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).header("Authorization","KakaoAK "+key).header("Accept","application/json").build();
      var upstream=HTTP.send(request,HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));res.setStatus(upstream.statusCode());res.setContentType("application/json; charset=UTF-8");res.getWriter().write(upstream.body());
    }catch(InterruptedException e){Thread.currentThread().interrupt();fail(res,502,"KAKAO_INTERRUPTED");}
    catch(Exception e){log("Kakao upstream unavailable",e);fail(res,502,"KAKAO_UPSTREAM_FAILED");}
  }
}
