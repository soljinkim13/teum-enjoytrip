package com.teum.service;
import com.teum.util.Json;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
/** Optional email transport. Uses an explicitly configured verified sender. */
public final class ResendResetSender implements PasswordResetService.Sender {
  private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
  public boolean available(){
    String key=System.getenv("RESEND_API_KEY"),from=System.getenv("TEUM_FROM_EMAIL"),origin=System.getenv("TEUM_PUBLIC_BASE_URL");
    return key!=null&&!key.isBlank()&&from!=null&&!from.isBlank()&&origin!=null&&origin.startsWith("https://");
  }
  public void send(String email,String token){
    String key=System.getenv("RESEND_API_KEY"),from=System.getenv("TEUM_FROM_EMAIL"),origin=System.getenv("TEUM_PUBLIC_BASE_URL");
    if(key==null||key.isBlank()||from==null||from.isBlank()||origin==null||!origin.startsWith("https://"))
      throw new ServiceError(503,"RESET_MAIL_NOT_CONFIGURED","비밀번호 찾기 이메일 기능이 아직 설정되지 않았습니다.");
    String link=origin.replaceAll("/+$","")+"/reset-password.html?token="+URLEncoder.encode(token,StandardCharsets.UTF_8);
    var payload=Map.of("from",from,"to",List.of(email),"subject","[틈] 비밀번호 재설정 링크",
      "text","틈 계정의 비밀번호를 다시 설정하려면 아래 링크를 여세요. 링크는 20분 후 만료되며 한 번만 사용할 수 있습니다.\n\n"+link+"\n\n요청하지 않았다면 이 메일을 무시하세요.");
    try{
      var request=HttpRequest.newBuilder(URI.create("https://api.resend.com/emails")).timeout(Duration.ofSeconds(8))
        .header("Authorization","Bearer "+key).header("Content-Type","application/json")
        .POST(HttpRequest.BodyPublishers.ofString(Json.stringify(payload),StandardCharsets.UTF_8)).build();
      var response=HTTP.send(request,HttpResponse.BodyHandlers.discarding());
      if(response.statusCode()<200||response.statusCode()>299)throw new ServiceError(502,"RESET_MAIL_FAILED","재설정 메일을 전송하지 못했습니다.");
    }catch(InterruptedException e){Thread.currentThread().interrupt();throw new ServiceError(502,"RESET_MAIL_FAILED","이메일 서버 응답이 중단됐습니다.");}
    catch(java.io.IOException e){throw new ServiceError(502,"RESET_MAIL_FAILED","이메일 서버에 연결하지 못했습니다.");}
  }
}
