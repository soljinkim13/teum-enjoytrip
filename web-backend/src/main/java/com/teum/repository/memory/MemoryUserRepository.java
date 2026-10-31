package com.teum.repository.memory;
import com.teum.repository.UserRepository;
import com.teum.model.User;
import java.util.*;
import java.util.concurrent.*;
public final class MemoryUserRepository implements UserRepository {
  private final ConcurrentMap<String,User> data=new ConcurrentHashMap<>();
  public Optional<User> byId(String id){return Optional.ofNullable(data.get(id));}
  public Optional<User> byEmail(String email){return data.values().stream().filter(u->u.email().equals(email)).findAny();}
  public synchronized void insert(User user){if(byEmail(user.email()).isPresent())throw new IllegalStateException("duplicate_email"); data.put(user.id(),user);}
  public synchronized void update(User user){if(byEmail(user.email()).filter(u->!u.id().equals(user.id())).isPresent())throw new IllegalStateException("duplicate_email");data.put(user.id(),user);}
  public void delete(String id){data.remove(id);}
}
