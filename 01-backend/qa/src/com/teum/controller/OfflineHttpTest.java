package com.teum.controller;
import com.sun.net.httpserver.HttpServer;
import com.teum.util.Json;
import jakarta.servlet.http.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
/** HTTP-level test of the actual ApiServlet dispatch, with test-only servlet façade. */
public final class OfflineHttpTest {
  private static final Map<String,TestSession> sessions=new ConcurrentHashMap<>();
  private static int checks=0;
  private static void check(boolean p,String name){checks++;if(!p)throw new AssertionError(name);}
  private static final class TestSession implements HttpSession {
    String id=UUID.randomUUID().toString();boolean invalid;
    final Map<String,Object> attrs=new ConcurrentHashMap<>();
    public Object getAttribute(String key){return attrs.get(key);}
    public void setAttribute(String key,Object val){attrs.put(key,val);}
    public void removeAttribute(String key){attrs.remove(key);}
    public void invalidate(){invalid=true;sessions.remove(id);attrs.clear();}
  }
  private static final class Browser {
    final CookieManager jar=new CookieManager(null,CookiePolicy.ACCEPT_ALL);
    final HttpClient client=HttpClient.newBuilder().cookieHandler(jar).connectTimeout(Duration.ofSeconds(2)).build();
    final String host;String csrf;
    Browser(int port){host="http://127.0.0.1:"+port;}
    Response request(String method,String path,Object data,boolean attachCsrf,String origin) throws Exception {
      var b=HttpRequest.newBuilder(URI.create(host+path)).timeout(Duration.ofSeconds(4));
      if(attachCsrf && csrf!=null)b.header("X-CSRF-Token",csrf);
      if(origin!=null)b.header("Origin",origin);
      if(data!=null){b.header("Content-Type","application/json");b.method(method,HttpRequest.BodyPublishers.ofString(Json.stringify(data)));}
      else b.method(method,HttpRequest.BodyPublishers.noBody());
      var res=client.send(b.build(),HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      Object json=Json.parse(res.body());return new Response(res.statusCode(),json);
    }
    @SuppressWarnings("unchecked") String init() throws Exception {
      var r=request("GET","/api/auth/session",null,false,null);check(r.status()==200,"session GET");
      csrf=(String)((Map<String,Object>)r.body()).get("csrfToken");return csrf;
    }
  }
  private record Response(int status,Object body) {
    @SuppressWarnings("unchecked") Map<String,Object> json(){return (Map<String,Object>)body;}
  }
  private static String sessionId(String cookie){if(cookie==null)return null;for(String item:cookie.split(";")){
    String text=item.trim();if(text.startsWith("JSESSIONID="))return text.substring(11); }return null;}
  private static void startHttpHandler(HttpServer server){
    var servlet=new ApiServlet();
    server.createContext("/api",exchange->{
      var bytes=exchange.getRequestBody().readAllBytes();
      var headers=new LinkedHashMap<String,String>();
      var writer=new StringWriter();var out=new PrintWriter(writer);
      final int[] status={200};
      final TestSession[] current={Optional.ofNullable(sessionId(exchange.getRequestHeaders().getFirst("Cookie"))).map(sessions::get).orElse(null)};
      final boolean[] newCookie={false};
      HttpServletRequest req=new HttpServletRequest(){
        public String getContextPath(){return "";}
        public String getServletPath(){return "/api";}
        public String getRequestURI(){return exchange.getRequestURI().getPath();}
        public java.util.Map<String,String[]> getParameterMap(){return java.util.Map.of();}
        public jakarta.servlet.RequestDispatcher getRequestDispatcher(String path){return (a,b)->{};}
        public String getMethod(){return exchange.getRequestMethod();}
        public String getPathInfo(){return exchange.getRequestURI().getPath().substring("/api".length());}
        public String getContentType(){return exchange.getRequestHeaders().getFirst("Content-Type");}
        public InputStream getInputStream(){return new ByteArrayInputStream(bytes);}
        public String getHeader(String key){return exchange.getRequestHeaders().getFirst(key);}
        public String getScheme(){return "http";}
        public String getServerName(){return "127.0.0.1";}
        public int getServerPort(){return server.getAddress().getPort();}
        public HttpSession getSession(boolean create){
          if(current[0]==null&&create){current[0]=new TestSession();sessions.put(current[0].id,current[0]);newCookie[0]=true;}
          return current[0];
        }
        public HttpSession getSession(){return getSession(true);}
        public String changeSessionId(){
          var s=(TestSession)getSession(true);sessions.remove(s.id);s.id=UUID.randomUUID().toString();sessions.put(s.id,s);newCookie[0]=true;return s.id;
        }
      };
      HttpServletResponse response=new HttpServletResponse(){
        public void sendError(int code){status[0]=code;}
        public void setStatus(int code){status[0]=code;}
        public void setCharacterEncoding(String charset){}
        public void setContentType(String val){headers.put("Content-Type",val);}
        public void setHeader(String name,String val){headers.put(name,val);}
        public PrintWriter getWriter(){return out;}
      };
      try { servlet.service(req,response); } catch(Exception e){e.printStackTrace();status[0]=500;writer.getBuffer().setLength(0);writer.write("{}");}
      out.flush();
      if(current[0]!=null && newCookie[0] && !current[0].invalid){headers.put("Set-Cookie","JSESSIONID="+current[0].id+"; Path=/; HttpOnly");}
      for(var entry:headers.entrySet())exchange.getResponseHeaders().add(entry.getKey(),entry.getValue());
      byte[] payload=writer.toString().getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(status[0],payload.length);
      try(var os=exchange.getResponseBody()){os.write(payload);}
    });
  }
  @SuppressWarnings("unchecked") public static void main(String[] args)throws Exception {
    var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
    startHttpHandler(server);server.start();
    try {
      Browser guest=new Browser(server.getAddress().getPort());
      Browser a=new Browser(server.getAddress().getPort());
      Browser b=new Browser(server.getAddress().getPort());
      guest.init();a.init();b.init();
      check(guest.request("GET","/api/trips",null,false,null).status()==401,"guest trips denied");
      var infoA=Map.of("email","a@example.com","nickname","A","password","password-A-1234");
      var infoB=Map.of("email","b@example.com","nickname","B","password","password-B-1234");
      check(a.request("POST","/api/auth/register",infoA,true,null).status()==201,"register A");
      check(b.request("POST","/api/auth/register",infoB,true,null).status()==201,"register B");
      check(a.request("POST","/api/auth/register",infoA,true,null).status()==409,"duplicate email");
      check(a.request("POST","/api/auth/login",Map.of("email","a@example.com","password","badpass"),true,null).status()==401,"incorrect password");
      check(a.request("POST","/api/auth/login",Map.of("email","a@example.com","password","password-A-1234"),false,null).status()==403,"csrf mandatory");
      check(a.request("POST","/api/auth/login",Map.of("email","a@example.com","password","password-A-1234"),true,"https://evil.example").status()==403,"bad origin blocked");
      check(a.request("POST","/api/auth/login",Map.of("email","a@example.com","password","password-A-1234"),true,null).status()==200,"login A");
      check(b.request("POST","/api/auth/login",Map.of("email","b@example.com","password","password-B-1234"),true,null).status()==200,"login B");
      var trip=Map.of("ownerUserId","fake-user","plannerInput",Map.of("tripSpan","day","transport","car"),
        "plan",Map.of("title","서울 반나절","places",List.of(Map.of("place",Map.of("title","덕수궁","lat",37.5,"lng",126.9),"day",1))));
      var stored=a.request("POST","/api/trips",trip,true,null);
      check(stored.status()==201,"trip created");
      String tripId=(String)stored.json().get("id");
      check(!"fake-user".equals(stored.json().get("ownerUserId")),"body owner ignored");
      check(a.request("GET","/api/trips",null,false,null).status()==200,"owner can list");
      check(b.request("GET","/api/trips/"+tripId,null,false,null).status()==404,"other user cannot read");
      check(b.request("PATCH","/api/trips/"+tripId,Map.of("plan",Map.of("places",List.of())),true,null).status()==404,"other user cannot edit");
      check(b.request("DELETE","/api/trips/"+tripId,null,true,null).status()==404,"other user cannot delete");
      check(a.request("GET","/api/trips/"+tripId,null,false,null).status()==200,"owner can read");
      check(a.request("PATCH","/api/trips/"+tripId,Map.of("plan",Map.of("title","수정됨","places",List.of())),true,null).status()==200,"owner can edit");
      check(a.request("DELETE","/api/trips/"+tripId,null,true,null).status()==200,"owner can delete");
      check(a.request("GET","/api/trips/"+tripId,null,false,null).status()==404,"deleted trip inaccessible");
      check(a.request("POST","/api/auth/logout",Map.of(),true,null).status()==200,"logout");
      check(a.request("GET","/api/trips",null,false,null).status()==401,"post logout access denied");
      check(a.request("POST","/api/auth/login",Map.of("email","a@example.com","password","password-A-1234"),true,null).status()==403,"stale csrf rejected");
      a.init();
      check(a.request("POST","/api/auth/login",Map.of("email","a@example.com","password","password-A-1234"),true,null).status()==200,"fresh csrf after logout works");
      System.out.println("OFFLINE HTTP API SCENARIO PASS ("+checks+" assertions)");
    }finally{server.stop(0);}
  }
}
