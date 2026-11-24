package com.teum.model;
import java.util.*;
public record Trip(String id,String ownerUserId,String createdAt,String updatedAt,Map<String,Object> plannerInput,Map<String,Object> plan,int schemaVersion){
  public Map<String,Object> publicData(){
    Map<String,Object> m=new LinkedHashMap<>();m.put("id",id);m.put("ownerUserId",ownerUserId);m.put("createdAt",createdAt);m.put("updatedAt",updatedAt);m.put("plannerInput",plannerInput);m.put("plan",plan);m.put("schemaVersion",schemaVersion);return m;
  }
}
