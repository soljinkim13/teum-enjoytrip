package com.teum.repository;
import java.util.*;
public interface PlaceRepository {
    List<Map<String,Object>> regions(Integer sido);
    Map<String,Object> detail(int contentId);
    List<Map<String,Object>> search(Integer area,Integer gugun,Integer type,String keyword,
                                     int page,int size,Double lat,Double lng,double radius);
}
