package com.teum.service;
import com.teum.repository.PreferenceRepository;
import java.time.Instant;
import java.util.*;
public final class PreferenceService {
  public static final List<String> CATEGORIES=List.of("nature","food","cafe","culture","history","shopping","photo","local","activity");
  private final PreferenceRepository repo;
  public PreferenceService(PreferenceRepository repo){this.repo=repo;}
  public Map<String,Object> get(String owner){return repo.get(owner);}
  private static double score(Object value){
    if(!(value instanceof Number n)||!Double.isFinite(n.doubleValue())||n.doubleValue()<0||n.doubleValue()>1)
      throw new ServiceError(400,"INVALID_PREFERENCE","취향 점수는 0부터 1까지의 숫자여야 합니다.");
    return n.doubleValue();
  }
  private static String choice(Map<String,Object> data,String key,String fallback,String... allowed){
    Object value=data.getOrDefault(key,fallback);
    if(!(value instanceof String s)||!List.of(allowed).contains(s))throw new ServiceError(400,"INVALID_PREFERENCE",key+" 값을 확인해 주세요.");
    return s;
  }
  public Map<String,Object> save(String owner,Map<String,Object> data){
    var p=new LinkedHashMap<String,Object>();
    Object version=data.getOrDefault("surveyVersion",1);
    if(!(version instanceof Number n)||n.doubleValue()!=n.intValue()||n.intValue()<1||n.intValue()>1000)
      throw new ServiceError(400,"INVALID_PREFERENCE","설문 버전을 확인해 주세요.");
    p.put("surveyVersion",((Number)version).intValue());
    Object completed=data.getOrDefault("completed",true);
    if(!(completed instanceof Boolean))throw new ServiceError(400,"INVALID_PREFERENCE","설문 완료 값을 확인해 주세요.");
    p.put("completed",completed);
    p.put("preferenceMode",choice(data,"preferenceMode","custom","custom","neutral"));
    for(String key:List.of("pace","discoveryStyle","foodImportance","cafeImportance","restImportance"))p.put(key,score(data.getOrDefault(key,0.5)));
    p.put("travelTolerance",choice(data,"travelTolerance","medium","low","medium","high"));
    p.put("walkingTolerance",choice(data,"walkingTolerance","medium","low","medium","high"));
    p.put("environmentPreference",choice(data,"environmentPreference","balanced","indoor","balanced","outdoor"));
    p.put("atmospherePreference",choice(data,"atmospherePreference","balanced","quiet","balanced","lively"));
    Object raw=data.getOrDefault("categoryWeights",Map.of());
    if(!(raw instanceof Map<?,?> weights))throw new ServiceError(400,"INVALID_PREFERENCE","카테고리 점수를 확인해 주세요.");
    var categories=new LinkedHashMap<String,Object>();
    for(String key:CATEGORIES)categories.put(key,score(weights.containsKey(key)?weights.get(key):0.5));
    p.put("categoryWeights",Collections.unmodifiableMap(categories));
    String now=Instant.now().toString();p.put("createdAt",now);p.put("updatedAt",now);
    return repo.save(owner,p);
  }
  public void delete(String owner){repo.delete(owner);}
}
