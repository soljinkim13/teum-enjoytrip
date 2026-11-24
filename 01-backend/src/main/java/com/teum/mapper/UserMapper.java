package com.teum.mapper;
import com.teum.model.User;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
@Mapper
public interface UserMapper {
    User byId(@Param("id") String id);
    User byEmail(@Param("email") String email);
    int insert(@Param("user") Map<String,Object> user);
    int update(@Param("user") Map<String,Object> user);
    int delete(@Param("id") String id);
}
