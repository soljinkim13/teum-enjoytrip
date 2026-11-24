package com.teum.mapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
@Mapper
public interface ResetTokenMapper {
    int put(@Param("hash") String hash,@Param("userId") String userId,@Param("expires") long expires);
    String validOwnerForUpdate(@Param("hash") String hash,@Param("now") long now);
    int delete(@Param("hash") String hash);
}
