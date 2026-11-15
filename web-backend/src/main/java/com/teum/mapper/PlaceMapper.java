package com.teum.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
@Mapper
public interface PlaceMapper {
    List<Map<String,Object>> regions(@Param("sido") Integer sido);
    Map<String,Object> detail(@Param("contentId") int contentId);
    List<Map<String,Object>> search(@Param("area") Integer area,
        @Param("gugun") Integer gugun,@Param("type") Integer type,
        @Param("keyword") String keyword,@Param("size") int size,@Param("offset") int offset,
        @Param("lat") Double lat,@Param("lng") Double lng,@Param("radius") double radius,
        @Param("latMin") Double latMin,@Param("latMax") Double latMax);
}
