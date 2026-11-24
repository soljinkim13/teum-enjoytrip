package com.teum;

import com.teum.repository.PlaceRepository;
import com.teum.repository.memory.*;
import com.teum.service.*;
import com.teum.spring.controller.*;
import com.teum.spring.service.*;
import com.teum.util.Json;
import jakarta.servlet.http.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.http.ResponseEntity;

/** Calls the real Spring Controller methods without starting Spring or executing SQL. */
public final class SpringControllerOfflineTest {
  private static int checks=0;
  private static void check(boolean okay,String message) {
    checks++;
    if(!okay)throw new AssertionError(message);
  }
  @SuppressWarnings("unchecked")
  private static Map<String,Object> object(ResponseEntity<String> response,int status) {
    check(response.getStatusCode().value()==status,"HTTP status should be "+status);
    return (Map<String,Object>)Json.parse(response.getBody());
  }
  private static class Session implements HttpSession {
    private final Map<String,Object> values=new HashMap<>();
    @Override public Object getAttribute(String key){return values.get(key);}
    @Override public void setAttribute(String key,Object value){values.put(key,value);}
    @Override public void removeAttribute(String key){values.remove(key);}
    @Override public void invalidate(){values.clear();}
  }
  private static class Request implements HttpServletRequest {
    Session session=new Session();String body="{}";String csrf=null;
    Request data(String json){body=json;return this;}
    Request csrf(){csrf=String.valueOf(session.getAttribute(ApiSupport.CSRF));return this;}
    @Override public HttpSession getSession(boolean create){return session;}
    @Override public HttpSession getSession(){return session;}
    @Override public String getContextPath(){return "";}
    @Override public String getServletPath(){return "";}
    @Override public String getRequestURI(){return "/api";}
    @Override public Map<String,String[]> getParameterMap(){return Map.of();}
    @Override public jakarta.servlet.RequestDispatcher getRequestDispatcher(String path){return null;}
    @Override public String getMethod(){return "GET";}
    @Override public String getPathInfo(){return null;}
    @Override public String getContentType(){return "application/json";}
    @Override public InputStream getInputStream(){return new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));}
    @Override public String getHeader(String name){return "X-CSRF-Token".equals(name)?csrf:null;}
    @Override public String getScheme(){return "http";}
    @Override public String getServerName(){return "localhost";}
    @Override public int getServerPort(){return 8080;}
    @Override public String changeSessionId(){return "rotated";}
  }
  private static void expectError(int status,Runnable callback,String label){
    try {callback.run();throw new AssertionError(label+" did not fail");}
    catch(ServiceError e){check(e.status==status,label+" status");}
  }
  private static String json(Map<String,Object> value){return Json.stringify(value);}
  public static void main(String[] args) throws IOException {
    var users=new UserService(new MemoryUserRepository());
    var trips=new TripService(new MemoryTripRepository());
    var prefs=new PreferenceService(new MemoryPreferenceRepository());
    var reset=new PasswordResetService(new MemoryUserRepository(),new MemoryResetTokenRepository(),
      new PasswordResetService.Sender(){public void send(String email,String token){}});
    var auth=new AuthController(users,reset,new PasswordResetFacade(reset));
    var account=new AccountService(users,trips,prefs);
    var userApi=new UserController(users,prefs,account);
    var tripApi=new TripController(trips);
    var placeApi=new PlaceController(new PlaceService(new PlaceRepository(){
      public List<Map<String,Object>> regions(Integer sido){return List.of(Map.of("code","1","name","테스트"));}
      public Map<String,Object> detail(int id){return Map.of("contentid",id,"title","테스트 관광지");}
      public List<Map<String,Object>> search(Integer area,Integer gugun,Integer type,String keyword,
        int page,int size,Double lat,Double lng,double radius){return List.of(Map.of("contentid",1,"title","테스트 관광지"));}
    }));
    var a=new Request();var b=new Request();
    check(object(auth.session(a),200).get("authenticated").equals(false),"initial session anonymous");
    auth.session(b);
    expectError(403,()->{try{auth.register(a.data("{}"));}catch(IOException e){throw new RuntimeException(e);}},"registration missing csrf");
    a.csrf();b.csrf();
    var profile=object(auth.register(a.data(json(Map.of("email","a@example.com","nickname","테스터","password","pass12345")))),201);
    check(profile.get("email").equals("a@example.com"),"register result email");
    object(auth.register(b.data(json(Map.of("email","b@example.com","nickname","테스터2","password","pass12345")))),201);
    check(object(auth.login(a.data(json(Map.of("email","a@example.com","password","pass12345")))),200).get("id").equals(profile.get("id")),"login user id");
    auth.login(b.data(json(Map.of("email","b@example.com","password","pass12345"))));
    check(object(userApi.me(a),200).get("id").equals(profile.get("id")),"me endpoint");
    object(userApi.update(a.data(json(Map.of("email","a@example.com","nickname","업데이트")))),200);
    check(object(userApi.me(a),200).get("nickname").equals("업데이트"),"profile update persisted");
    var saved=object(userApi.savePreferences(a.data(json(Map.of("pace",.7,"categoryWeights",Map.of("food",.8))))),200);
    check(((Map<?,?>)saved.get("categoryWeights")).get("food").equals(.8),"preference save");
    check(object(userApi.preferences(a),200).get("preference")!=null,"preference load");
    check(object(userApi.preferences(b),200).get("preference")==null,"preference isolation");
    var tripBody=Map.<String,Object>of("plannerInput",Map.of("tripSpan","day"),
       "plan",Map.of("title","여행","places",List.of()));
    var trip=object(tripApi.create(a.data(json(tripBody))),201);
    var id=String.valueOf(trip.get("id"));
    check(!trip.get("ownerUserId").equals("b@example.com"),"trip owner server derived");
    check(object(tripApi.detail(id,a),200).get("id").equals(id),"own trip read");
    expectError(404,()->tripApi.detail(id,b),"other user's trip access");
    object(tripApi.update(id,a.data(json(Map.of("plan",Map.of("title","수정","places",List.of()))))),200);
    check(((Map<?,?>)object(tripApi.detail(id,a),200).get("plan")).get("title").equals("수정"),"trip update");
    object(tripApi.delete(id,a),200);
    expectError(404,()->tripApi.detail(id,a),"deleted trip");
    check(object(placeApi.detail("1"),200).get("title").equals("테스트 관광지"),"place detail");
    check(placeApi.regions().getStatusCode().value()==200,"regions controller");
    check(placeApi.search(a).getStatusCode().value()==200,"places controller");
    object(auth.logout(a),200);
    expectError(401,()->userApi.me(a),"logout restricts profile");
    auth.session(a);a.csrf();auth.login(a.data(json(Map.of("email","a@example.com","password","pass12345"))));
    object(userApi.delete(a.data(json(Map.of("currentPassword","pass12345")))),200);
    expectError(401,()->userApi.me(a),"deleted account restricted");
    System.out.println("SPRING CONTROLLER OFFLINE: PASS ("+checks+" assertions; no Spring runtime/SQL)");
  }
}
