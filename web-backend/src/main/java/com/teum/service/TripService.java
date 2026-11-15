package com.teum.service;
import com.teum.model.Trip;
import com.teum.repository.TripRepository;
import com.teum.util.Json;
import java.time.Instant;
import java.util.*;
public final class TripService {
  private final TripRepository repo;
  public TripService(TripRepository repo){this.repo=repo;}
  public List<Trip> list(String owner){return repo.listByOwner(owner);}
  public Trip get(String owner,String id){return repo.byOwnerAndId(owner,id).orElseThrow(()->new ServiceError(404,"TRIP_NOT_FOUND","해당 일정을 찾을 수 없습니다."));}
  private static Map<String,Object> requiredMap(Object object,String key){
    if(!(object instanceof Map<?,?> raw))throw new ServiceError(400,"INVALID_TRIP",key+" 정보를 확인해 주세요.");
    Map<String,Object> copy=new LinkedHashMap<>();for(var e:raw.entrySet())if(e.getKey() instanceof String k)copy.put(k,e.getValue());return copy;
  }
  private static void validate(Map<String,Object> input,Map<String,Object> plan){
    Object places=plan.get("places");if(!(places instanceof List<?> l)||l.size()>100)throw new ServiceError(400,"INVALID_TRIP","일정 장소 목록이 올바르지 않습니다.");
    if(Json.stringify(plan).length()>750000||Json.stringify(input).length()>100000)throw new ServiceError(413,"TRIP_TOO_LARGE","저장 가능한 일정 크기를 초과했습니다.");
  }
  public Trip create(String owner,Map<String,Object> body){Map<String,Object> input=requiredMap(body.get("plannerInput"),"plannerInput"),plan=requiredMap(body.get("plan"),"plan");validate(input,plan);
    String now=Instant.now().toString();Trip trip=new Trip(UUID.randomUUID().toString(),owner,now,now,input,plan,1);repo.insert(trip);return trip;
  }
  public Trip update(String owner,String id,Map<String,Object> body){Trip old=get(owner,id);
    Map<String,Object> input=body.containsKey("plannerInput")?requiredMap(body.get("plannerInput"),"plannerInput"):old.plannerInput();
    Map<String,Object> plan=body.containsKey("plan")?requiredMap(body.get("plan"),"plan"):old.plan();validate(input,plan);
    Trip trip=new Trip(id,owner,old.createdAt(),Instant.now().toString(),input,plan,1);repo.update(trip);return trip;
  }
  public void delete(String owner,String id){get(owner,id);repo.delete(owner,id);}
  public void deleteAll(String owner){repo.deleteByOwner(owner);}
}
