package com.teum.repository.mybatis;
import com.teum.mapper.ResetTokenMapper;
import com.teum.repository.ResetTokenRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
@Repository
public class MyBatisResetTokenRepository implements ResetTokenRepository {
    private final ResetTokenMapper mapper;
    public MyBatisResetTokenRepository(ResetTokenMapper mapper) { this.mapper=mapper; }
    @Override public void put(String hash,String userId,long expires) { mapper.put(hash,userId,expires); }
    @Transactional
    @Override public String consume(String hash,long now) {
        String userId=mapper.validOwnerForUpdate(hash,now);
        if(userId!=null)mapper.delete(hash);
        return userId;
    }
}
