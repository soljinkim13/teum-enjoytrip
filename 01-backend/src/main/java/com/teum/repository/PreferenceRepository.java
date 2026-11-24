package com.teum.repository;
import java.util.Map;
public interface PreferenceRepository {
  Map<String,Object> get(String userId);
  Map<String,Object> save(String userId,Map<String,Object> preference);
  void delete(String userId);
}
