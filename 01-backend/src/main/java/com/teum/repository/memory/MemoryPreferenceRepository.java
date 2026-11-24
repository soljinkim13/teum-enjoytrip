package com.teum.repository.memory;
import com.teum.repository.PreferenceRepository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
public final class MemoryPreferenceRepository implements PreferenceRepository {
  private final Map<String,Map<String,Object>> items=new ConcurrentHashMap<>();
  public Map<String,Object> get(String userId){return items.get(userId);}
  public Map<String,Object> save(String userId,Map<String,Object> preference){
    var saved=new LinkedHashMap<>(preference);var old=items.get(userId);
    if(old!=null)saved.put("createdAt",old.get("createdAt"));
    items.put(userId,Collections.unmodifiableMap(saved));return saved;
  }
  public void delete(String userId){items.remove(userId);}
}
