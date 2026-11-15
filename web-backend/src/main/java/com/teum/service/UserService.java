package com.teum.service;
import com.teum.model.User;
import com.teum.repository.UserRepository;
import com.teum.security.Passwords;
import java.time.Instant;
import java.util.*;
public final class UserService {
  private final UserRepository users;
  public UserService(UserRepository users){this.users=users;}
  public static String validEmail(String value){String email=value==null?"":value.trim().toLowerCase(Locale.ROOT);
    if(email.length()>254||!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw new ServiceError(400,"INVALID_EMAIL","올바른 이메일을 입력해 주세요.");return email;}
  public static String validNickname(String value){String nick=value==null?"":value.trim();if(nick.length()<1||nick.length()>32)throw new ServiceError(400,"INVALID_NICKNAME","닉네임은 1~32자로 입력해 주세요.");return nick;}
  public static String validPassword(String value){if(value==null||value.length()<8||value.length()>128)throw new ServiceError(400,"INVALID_PASSWORD","비밀번호는 8~128자로 입력해 주세요.");return value;}
  public User register(String email,String password,String nickname){email=validEmail(email);validPassword(password);nickname=validNickname(nickname);
    if(users.byEmail(email).isPresent())throw new ServiceError(409,"DUPLICATE_EMAIL","이미 가입된 이메일입니다.");
    String now=Instant.now().toString();User user=new User(UUID.randomUUID().toString(),email,Passwords.hash(password),nickname,"active",now,now);
    try{users.insert(user);}catch(IllegalStateException e){if(!"duplicate_email".equals(e.getMessage()))throw e;throw new ServiceError(409,"DUPLICATE_EMAIL","이미 가입된 이메일입니다.");}return user;
  }
  public User login(String email,String password){email=validEmail(email);
    User user=users.byEmail(email).orElse(null);
    if(user==null||!"active".equals(user.status())||!Passwords.verify(password==null?"":password,user.passwordHash()))throw new ServiceError(401,"INVALID_CREDENTIALS","이메일 또는 비밀번호가 올바르지 않습니다.");return user;
  }
  public User get(String id){return users.byId(id).filter(u->"active".equals(u.status())).orElseThrow(()->new ServiceError(401,"NOT_AUTHENTICATED","로그인이 필요합니다."));}
  public User update(String id,String email,String nickname){User user=get(id);email=validEmail(email);nickname=validNickname(nickname);
    if(users.byEmail(email).filter(u->!u.id().equals(id)).isPresent())throw new ServiceError(409,"DUPLICATE_EMAIL","이미 가입된 이메일입니다.");
    User changed=user.updated(email,nickname,Instant.now().toString());try{users.update(changed);}catch(IllegalStateException e){if(!"duplicate_email".equals(e.getMessage()))throw e;throw new ServiceError(409,"DUPLICATE_EMAIL","이미 가입된 이메일입니다.");}return changed;
  }
  public void changePassword(String id,String current,String next){User user=get(id);
    if(!Passwords.verify(current==null?"":current,user.passwordHash()))throw new ServiceError(403,"INVALID_CREDENTIALS","현재 비밀번호를 확인해 주세요.");
    validPassword(next);users.update(user.password(Passwords.hash(next),Instant.now().toString()));
  }
  public void delete(String id,String current){User user=get(id);
    if(!Passwords.verify(current==null?"":current,user.passwordHash()))throw new ServiceError(403,"INVALID_CREDENTIALS","비밀번호 확인이 필요합니다.");users.delete(id);
  }
}
