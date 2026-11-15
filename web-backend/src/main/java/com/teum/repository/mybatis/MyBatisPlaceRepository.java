package com.teum.repository.mybatis;
import com.teum.mapper.PlaceMapper;
import com.teum.repository.PlaceRepository;
import java.util.*;
import org.springframework.stereotype.Repository;
@Repository
public class MyBatisPlaceRepository implements PlaceRepository {
    private final PlaceMapper mapper;
    public MyBatisPlaceRepository(PlaceMapper mapper) { this.mapper=mapper; }
    @Override public List<Map<String,Object>> regions(Integer sido) { return mapper.regions(sido); }
    @Override public Map<String,Object> detail(int contentId) { return mapper.detail(contentId); }
    @Override public List<Map<String,Object>> search(Integer area,Integer gugun,Integer type,String keyword,
           int page,int size,Double lat,Double lng,double radius) {
        Double latMin=lat==null?null:Math.max(-90,lat-radius/111000.0);
        Double latMax=lat==null?null:Math.min(90,lat+radius/111000.0);
        return mapper.search(area,gugun,type,keyword,size,(page-1)*size,lat,lng,radius,latMin,latMax);
    }
}
