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
@WebServlet("/api/algorithm/*")
public final class AlgorithmServlet extends HttpServlet {
  private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
  private static void proxy(HttpServletRequest req,HttpServletResponse res,String endpoint)throws IOException{
    int port=Integer.parseInt(System.getenv().getOrDefault("TEUM_JAVA_PORT","8787"));String path="/"+endpoint;
    try{
      var b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).timeout(Duration.ofSeconds(3));
      if("optimize".equals(endpoint)){ByteArrayOutputStream raw=new ByteArrayOutputStream();req.getInputStream().transferTo(raw);
        if(raw.size()>128000){res.sendError(413);return;}
        b.POST(HttpRequest.BodyPublishers.ofByteArray(raw.toByteArray())).header("Content-Type","application/json");}
      else b.GET();
      var response=HTTP.send(b.build(),HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      res.setStatus(response.statusCode());res.setContentType("application/json; charset=UTF-8");res.getWriter().write(response.body());
    }catch(InterruptedException e){Thread.currentThread().interrupt();unavailable(res);}
    catch(Exception e){unavailable(res);}
  }
  private static void unavailable(HttpServletResponse res)throws IOException{res.setStatus(503);res.setContentType("application/json; charset=UTF-8");res.getWriter().write(Json.stringify(Map.of("error","JAVA_OPTIMIZER_UNAVAILABLE")));}
  protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException{if("/health".equals(req.getPathInfo()))proxy(req,res,"health");else res.sendError(404);}
  protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException{if("/optimize".equals(req.getPathInfo()))proxy(req,res,"optimize");else res.sendError(404);}
}
