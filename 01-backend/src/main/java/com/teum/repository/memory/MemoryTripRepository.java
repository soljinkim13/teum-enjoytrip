package com.teum.repository.memory;
import com.teum.repository.TripRepository;
import com.teum.model.Trip;
import java.util.*;
import java.util.concurrent.*;
public final class MemoryTripRepository implements TripRepository {
  private final ConcurrentMap<String,Trip> data=new ConcurrentHashMap<>();
  public List<Trip> listByOwner(String id){return data.values().stream().filter(t->t.ownerUserId().equals(id)).sorted(Comparator.comparing(Trip::createdAt).reversed()).toList();}
  public Optional<Trip> byOwnerAndId(String owner,String id){return Optional.ofNullable(data.get(id)).filter(t->t.ownerUserId().equals(owner));}
  public void insert(Trip trip){data.put(trip.id(),trip);}
  public void update(Trip trip){data.computeIfPresent(trip.id(),(id,existing)->existing.ownerUserId().equals(trip.ownerUserId())?trip:existing);}
  public boolean delete(String owner,String id){Trip previous=data.get(id);return previous!=null&&previous.ownerUserId().equals(owner)&&data.remove(id,previous);}
  public void deleteByOwner(String owner){data.entrySet().removeIf(e->e.getValue().ownerUserId().equals(owner));}
}
