package com.teum.repository.mybatis;
import com.teum.mapper.PreferenceMapper;
import com.teum.repository.PreferenceRepository;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
@Repository
public class MyBatisPreferenceRepository implements PreferenceRepository {
    private final PreferenceMapper mapper;
    public MyBatisPreferenceRepository(PreferenceMapper mapper) { this.mapper=mapper; }
    @Override public Map<String,Object> get(String userId) {
        Map<String,Object> result=mapper.get(userId);
        if(result==null)return null;
        Map<String,Object> out=new LinkedHashMap<>(result);
        Object completed=out.get("completed");
        out.put("completed",completed instanceof Boolean b?b:
            completed instanceof Number n&&n.intValue()!=0);
        Map<String,Object> weights=new LinkedHashMap<>();
        for(Map<String,Object> row:mapper.weights(userId)) {
            weights.put(String.valueOf(row.get("categoryCode")),row.get("weight"));
        }
        out.put("categoryWeights",weights);
        return out;
    }
    @Transactional
    @Override public Map<String,Object> save(String userId,Map<String,Object> preference) {
        mapper.upsert(userId,preference);
        mapper.deleteWeights(userId);
        @SuppressWarnings("unchecked")
        Map<String,Object> weights=(Map<String,Object>)preference.get("categoryWeights");
        for(var entry:weights.entrySet()) {
            mapper.insertWeight(userId,entry.getKey(),((Number)entry.getValue()).doubleValue());
        }
        return get(userId);
    }
    @Override public void delete(String userId) { mapper.delete(userId); }
}
