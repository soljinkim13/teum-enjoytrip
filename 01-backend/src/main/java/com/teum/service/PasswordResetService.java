package com.teum.service;
import com.teum.repository.*;
import com.teum.model.User;
import com.teum.security.Passwords;
import java.security.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
public final class PasswordResetService {
  public interface Sender { default boolean available(){return true;} void send(String email,String token); }
  private final UserRepository users;
  private final ResetTokenRepository tokens;
  private final Sender sender;
  private final SecureRandom random=new SecureRandom();
  private final ConcurrentMap<String,Long> lastSent=new ConcurrentHashMap<>();
  public PasswordResetService(UserRepository users,ResetTokenRepository tokens,Sender sender){this.users=users;this.tokens=tokens;this.sender=sender;}
  private static String hash(String token){try{byte[] d=MessageDigest.getInstance("SHA-256").digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));return HexFormat.of().formatHex(d);}catch(Exception e){throw new IllegalStateException(e);}}
  public void request(String email){
    email=UserService.validEmail(email);
    if(!sender.available())throw new ServiceError(503,"RESET_MAIL_NOT_CONFIGURED","비밀번호 찾기 이메일 기능이 아직 설정되지 않았습니다.");
    long now=Instant.now().getEpochSecond();
    Long last=lastSent.get(email);if(last!=null&&now-last<60)return;
    User user=users.byEmail(email).orElse(null);
    if(user==null||!"active".equals(user.status()))return;
    byte[] bytes=new byte[32];random.nextBytes(bytes);String secret=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    tokens.put(hash(secret),user.id(),now+20*60);
    sender.send(email,secret);
    lastSent.put(email,now);
  }
  public void confirm(String token,String newPassword){
    UserService.validPassword(newPassword);
    if(token==null||!token.matches("[A-Za-z0-9_-]{40,60}"))throw new ServiceError(400,"INVALID_RESET_TOKEN","재설정 링크가 올바르지 않습니다.");
    String userId=tokens.consume(hash(token),Instant.now().getEpochSecond());
    if(userId==null)throw new ServiceError(400,"RESET_TOKEN_EXPIRED","링크가 만료되었거나 이미 사용됐습니다.");
    User user=users.byId(userId).orElseThrow(()->new ServiceError(400,"RESET_TOKEN_EXPIRED","사용할 수 없는 링크입니다."));
    users.update(user.password(Passwords.hash(newPassword),Instant.now().toString()));
  }
}
