package com.teum.model;
import java.util.*;
public record User(String id,String email,String passwordHash,String nickname,String status,String createdAt,String updatedAt) {
  public Map<String,Object> publicData(){
    Map<String,Object> m=new LinkedHashMap<>();m.put("id",id);m.put("email",email);m.put("nickname",nickname);m.put("status",status);m.put("createdAt",createdAt);m.put("updatedAt",updatedAt);return m;
  }
  public User updated(String email,String nickname,String at){return new User(id,email,passwordHash,nickname,status,createdAt,at);}
  public User password(String hash,String at){return new User(id,email,hash,nickname,status,createdAt,at);}
}
