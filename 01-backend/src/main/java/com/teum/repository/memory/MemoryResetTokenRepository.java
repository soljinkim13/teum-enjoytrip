package com.teum.repository.memory;
import com.teum.repository.ResetTokenRepository;
import java.util.concurrent.*;
public final class MemoryResetTokenRepository implements ResetTokenRepository {
  record Entry(String userId,long expiry){}
  private final ConcurrentMap<String,Entry> entries=new ConcurrentHashMap<>();
  public void put(String hash,String uid,long expires){entries.put(hash,new Entry(uid,expires));}
  public String consume(String hash,long now){Entry entry=entries.remove(hash);return entry!=null&&entry.expiry()>now?entry.userId():null;}
}
