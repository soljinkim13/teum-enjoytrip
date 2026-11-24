package com.teum.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
@Mapper
public interface TripMapper {
    List<Map<String,Object>> list(@Param("owner") String owner);
    Map<String,Object> find(@Param("owner") String owner,@Param("id") String id);
    int insert(@Param("trip") Map<String,Object> trip);
    int update(@Param("trip") Map<String,Object> trip);
    int delete(@Param("owner") String owner,@Param("id") String id);
    int deleteByOwner(@Param("owner") String owner);
    int deleteStops(@Param("tripId") String tripId);
    int insertStop(@Param("stop") Map<String,Object> stop);
}
