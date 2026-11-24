package com.teum.mapper;
import java.util.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
@Mapper
public interface PreferenceMapper {
    Map<String,Object> get(@Param("userId") String userId);
    List<Map<String,Object>> weights(@Param("userId") String userId);
    int upsert(@Param("userId") String userId,@Param("p") Map<String,Object> preference);
    int deleteWeights(@Param("userId") String userId);
    int insertWeight(@Param("userId") String userId,@Param("category") String category,@Param("weight") double weight);
    int delete(@Param("userId") String userId);
}
