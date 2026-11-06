package com.teum.service;
import com.teum.repository.jdbc.JdbcPlaceRepository;
import java.util.*;
public final class PlaceService {
  private final JdbcPlaceRepository repo;
  public PlaceService(JdbcPlaceRepository repo){this.repo=repo;}
  private void ready(){if(repo==null)throw new ServiceError(503,"DATABASE_REQUIRED","관광지 DB 연결이 필요합니다. JDBC 설정을 확인해 주세요.");}
  private static String value(Map<String,String[]> query,String key){String[] v=query.get(key);return v==null||v.length==0?"":v[0].trim();}
  private static Integer integer(String value,int min,int max){
    if(value.isBlank())return null;
    try{int n=Integer.parseInt(value);if(n<min||n>max)throw new NumberFormatException();return n;}
    catch(NumberFormatException e){throw new ServiceError(400,"INVALID_QUERY","조회 조건의 숫자 범위를 확인해 주세요.");}
  }
  private static double number(String value,double min,double max){
    try{double n=Double.parseDouble(value);if(!Double.isFinite(n)||n<min||n>max)throw new NumberFormatException();return n;}
    catch(NumberFormatException e){throw new ServiceError(400,"INVALID_QUERY","좌표 또는 반경을 확인해 주세요.");}
  }
  public List<Map<String,Object>> regions(){ready();return repo.regions(null);}
  public List<Map<String,Object>> subregions(String sido){Integer code=integer(sido,1,999);if(code==null)throw new ServiceError(400,"INVALID_QUERY","시도 코드가 필요합니다.");ready();return repo.regions(code);}
  public Map<String,Object> detail(String id){
    Integer code=integer(id,1,Integer.MAX_VALUE);if(code==null)throw new ServiceError(400,"INVALID_QUERY","관광지 ID가 필요합니다.");
    ready();var result=repo.detail(code);if(result==null)throw new ServiceError(404,"PLACE_NOT_FOUND","해당 관광지를 찾을 수 없습니다.");return result;
  }
  public List<Map<String,Object>> search(Map<String,String[]> q){
    Integer area=integer(value(q,"areaCode"),1,999),gugun=integer(value(q,"sigunguCode"),1,999),type=integer(value(q,"contentTypeId"),1,999);
    if(gugun!=null&&area==null)throw new ServiceError(400,"INVALID_QUERY","시군구 조회에는 시도 코드가 필요합니다.");
    if(type!=null&&!List.of(12,14,15,25,28,32,38,39).contains(type))throw new ServiceError(400,"INVALID_QUERY","지원하지 않는 관광지 유형입니다.");
    int page=Optional.ofNullable(integer(value(q,"page"),1,100000)).orElse(1),size=Optional.ofNullable(integer(value(q,"size"),1,100)).orElse(20);
    String keyword=value(q,"keyword");if(keyword.length()>100)throw new ServiceError(400,"INVALID_QUERY","검색어는 100자 이내로 입력해 주세요.");
    String lat=value(q,"lat"),lng=value(q,"lng");
    if(lat.isBlank()!=lng.isBlank())throw new ServiceError(400,"INVALID_QUERY","위도와 경도를 함께 입력해 주세요.");
    Double latitude=lat.isBlank()?null:number(lat,-90,90),longitude=lng.isBlank()?null:number(lng,-180,180);
    double radius=value(q,"radius").isBlank()?2000:number(value(q,"radius"),1,20000);
    ready();return repo.search(area,gugun,type,keyword,page,size,latitude,longitude,radius);
  }
}
