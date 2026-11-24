package com.teum.repository;
import com.teum.model.User;
import java.util.Optional;
public interface UserRepository {
  Optional<User> byId(String id);
  Optional<User> byEmail(String email);
  void insert(User user);
  void update(User user);
  void delete(String userId);
}
