package com.teum.repository.mybatis;
import com.teum.mapper.UserMapper;
import com.teum.model.User;
import com.teum.repository.UserRepository;
import java.util.Optional;
import java.util.Map;
import java.util.LinkedHashMap;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
@Repository
public class MyBatisUserRepository implements UserRepository {
    private final UserMapper mapper;
    public MyBatisUserRepository(UserMapper mapper) { this.mapper=mapper; }
    @Override public Optional<User> byId(String id) { return Optional.ofNullable(mapper.byId(id)); }
    @Override public Optional<User> byEmail(String email) { return Optional.ofNullable(mapper.byEmail(email)); }
    // Bind record components explicitly instead of relying on OGNL record accessor discovery.
    private static Map<String,Object> values(User user) {
        Map<String,Object> row=new LinkedHashMap<>();
        row.put("id",user.id());row.put("email",user.email());
        row.put("passwordHash",user.passwordHash());row.put("nickname",user.nickname());
        row.put("status",user.status());row.put("createdAt",user.createdAt());
        row.put("updatedAt",user.updatedAt());
        return row;
    }
    @Override public void insert(User user) {
        try { mapper.insert(values(user)); }
        catch(DuplicateKeyException e) { throw new IllegalStateException("duplicate_email",e); }
    }
    @Override public void update(User user) {
        try { mapper.update(values(user)); }
        catch(DuplicateKeyException e) { throw new IllegalStateException("duplicate_email",e); }
    }
    @Override public void delete(String userId) { mapper.delete(userId); }
}
