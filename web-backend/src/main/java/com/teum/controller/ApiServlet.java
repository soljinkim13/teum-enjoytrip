package com.teum.controller;
import com.teum.config.Services;
import com.teum.model.*;
import com.teum.service.*;
import com.teum.util.Json;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
@WebServlet("/api/*")
public final class ApiServlet extends HttpServlet {
  private static final String UID="teum.auth.userId",CSRF="teum.auth.csrf";
  private static String field(Map<String,Object> m,String k){Object o=m.get(k);return o instanceof String s?s:"";}
  private static String token(HttpSession session){String token=(String)session.getAttribute(CSRF);if(token==null){token=UUID.randomUUID()+"-"+UUID.randomUUID();session.setAttribute(CSRF,token);}return token;}
  private static String owner(HttpServletRequest req){HttpSession session=req.getSession(false);String id=session==null?null:(String)session.getAttribute(UID);
    if(id==null)throw new ServiceError(401,"NOT_AUTHENTICATED","로그인이 필요합니다.");return id;}
  private static void write(HttpServletResponse res,int status,Object payload)throws IOException{
    res.setStatus(status);res.setCharacterEncoding("UTF-8");res.setContentType("application/json; charset=UTF-8");res.setHeader("Cache-Control","no-store");res.getWriter().write(Json.stringify(payload));
  }
  private static Map<String,Object> object(String... kv){Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<kv.length;i+=2)m.put(kv[i],kv[i+1]);return m;}
  @SuppressWarnings("unchecked") private static Map<String,Object> body(HttpServletRequest req)throws IOException{
    if(!Optional.ofNullable(req.getContentType()).orElse("").toLowerCase(Locale.ROOT).startsWith("application/json"))throw new ServiceError(415,"JSON_REQUIRED","JSON 요청이 필요합니다.");
    int limit=900000;ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;
    InputStream stream=req.getInputStream();
    while((n=stream.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>limit)throw new ServiceError(413,"REQUEST_TOO_LARGE","요청 크기를 초과했습니다.");}
    Object parsed=Json.parse(out.toString(StandardCharsets.UTF_8));if(!(parsed instanceof Map<?,?> data))throw new ServiceError(400,"INVALID_JSON","JSON 객체를 입력해 주세요.");
    return (Map<String,Object>)data;
  }
  private static void checkCsrf(HttpServletRequest req){HttpSession session=req.getSession(false);
    String expected=session==null?null:(String)session.getAttribute(CSRF);
    String actual=req.getHeader("X-CSRF-Token");
    if(expected==null||actual==null||!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),actual.getBytes(StandardCharsets.UTF_8)))
      throw new ServiceError(403,"CSRF_REQUIRED","세션 보안 토큰이 필요합니다. 페이지를 새로고침해 주세요.");
    String origin=req.getHeader("Origin");if(origin!=null&&!origin.isBlank()){
      String expectedOrigin=req.getScheme()+"://"+req.getServerName()+((req.getServerPort()==80&&"http".equals(req.getScheme()))||(req.getServerPort()==443&&"https".equals(req.getScheme()))?"":":"+req.getServerPort());
      if(!origin.equals(expectedOrigin))throw new ServiceError(403,"BAD_ORIGIN","허용되지 않는 요청 출처입니다.");
    }
  }
  protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException{dispatch(req,res);}
  protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException{dispatch(req,res);}
  @Override protected void service(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
    if("PATCH".equals(req.getMethod())){dispatch(req,res);return;}super.service(req,res);
  }
  protected void doDelete(HttpServletRequest req,HttpServletResponse res)throws IOException{dispatch(req,res);}
  private void dispatch(HttpServletRequest req,HttpServletResponse res)throws IOException{
    String path=Optional.ofNullable(req.getPathInfo()).orElse("");String method=req.getMethod();
    try{
      if(!"GET".equals(method))checkCsrf(req);
      Services service=Services.get();
      if(path.equals("/regions")&&method.equals("GET")){write(res,200,service.places.regions());return;}
      if(path.matches("/regions/[0-9]+/subregions")&&method.equals("GET")){write(res,200,service.places.subregions(path.split("/")[2]));return;}
      if(path.equals("/places")&&method.equals("GET")){write(res,200,service.places.search(req.getParameterMap()));return;}
      if(path.matches("/places/[0-9]+")&&method.equals("GET")){write(res,200,service.places.detail(path.substring(8)));return;}
      if(path.equals("/users/me/preferences")){
        String id=owner(req);service.users.get(id);
        switch(method){
          case "GET"->write(res,200,Collections.singletonMap("preference",service.preferences.get(id)));
          case "POST"->write(res,200,service.preferences.save(id,body(req)));
          case "DELETE"->{service.preferences.delete(id);write(res,200,Map.of("ok",true));}
          default->write(res,405,object("error","METHOD_NOT_ALLOWED"));
        }return;
      }
      if(path.equals("/auth/session")&&method.equals("GET")){
        HttpSession session=req.getSession(true);String id=(String)session.getAttribute(UID);
        User user=null;if(id!=null){try{user=service.users.get(id);}catch(ServiceError e){session.removeAttribute(UID);}}
        write(res,200,Map.of("csrfToken",token(session),"authenticated",user!=null,"user",user==null?Map.of():user.publicData()));return;
      }
      if(path.equals("/auth/register")&&method.equals("POST")){
        var data=body(req);User user=service.users.register(field(data,"email"),field(data,"password"),field(data,"nickname"));write(res,201,user.publicData());return;
      }
      if(path.equals("/auth/password-reset/request")&&method.equals("POST")){
        var data=body(req);service.resets.request(field(data,"email"));
        write(res,200,Map.of("message","가입된 계정이라면 비밀번호 재설정 안내 메일을 전송합니다."));return;
      }
      if(path.equals("/auth/password-reset/confirm")&&method.equals("POST")){
        var data=body(req);service.resets.confirm(field(data,"token"),field(data,"newPassword"));
        write(res,200,Map.of("ok",true));return;
      }
      if(path.equals("/auth/login")&&method.equals("POST")){
        var data=body(req);User user=service.users.login(field(data,"email"),field(data,"password"));
        HttpSession session=req.getSession(true);req.changeSessionId();session.setAttribute(UID,user.id());
        write(res,200,user.publicData());return;
      }
      if(path.equals("/auth/logout")&&method.equals("POST")){
        HttpSession session=req.getSession(false);if(session!=null){session.invalidate();}
        write(res,200,Map.of("ok",true));return;
      }
      if(path.equals("/users/me")&&method.equals("GET")){write(res,200,service.users.get(owner(req)).publicData());return;}
      if(path.equals("/users/me")&&method.equals("PATCH")){
        var data=body(req);write(res,200,service.users.update(owner(req),field(data,"email"),field(data,"nickname")).publicData());return;
      }
      if(path.equals("/users/me/password")&&method.equals("PATCH")){
        var data=body(req);service.users.changePassword(owner(req),field(data,"currentPassword"),field(data,"newPassword"));write(res,200,Map.of("ok",true));return;
      }
      if(path.equals("/users/me")&&method.equals("DELETE")){
        String id=owner(req);var data=body(req);service.users.get(id);
        // Delete user first. FK ON DELETE CASCADE deletes trips in JDBC; in-memory data explicitly cleared.
        service.users.delete(id,field(data,"currentPassword"));service.trips.deleteAll(id);service.preferences.delete(id);req.getSession(false).invalidate();
        write(res,200,Map.of("ok",true));return;
      }
      if(path.equals("/trips")&&method.equals("GET")){
        write(res,200,service.trips.list(owner(req)).stream().map(Trip::publicData).toList());return;
      }
      if(path.equals("/trips")&&method.equals("POST")){write(res,201,service.trips.create(owner(req),body(req)).publicData());return;}
      if(path.startsWith("/trips/")&&path.length()>7){String id=path.substring(7);if(id.contains("/"))throw new ServiceError(404,"NOT_FOUND","찾을 수 없습니다.");
        String userId=owner(req);
        switch(method){case "GET"->write(res,200,service.trips.get(userId,id).publicData());
          case "PATCH"->write(res,200,service.trips.update(userId,id,body(req)).publicData());
          case "DELETE"->{service.trips.delete(userId,id);write(res,200,Map.of("ok",true));}
          default->write(res,405,object("error","METHOD_NOT_ALLOWED"));}return;
      }
      write(res,404,object("error","NOT_FOUND"));
    }catch(ServiceError e){write(res,e.status,Map.of("error",e.code,"message",e.getMessage()));}
    catch(IllegalArgumentException e){write(res,400,Map.of("error","BAD_REQUEST","message","요청 데이터를 확인해 주세요."));}
    catch(Exception e){log("TEUM API failure",e);write(res,500,Map.of("error","INTERNAL_ERROR","message","서버 오류가 발생했습니다."));}
  }
}
