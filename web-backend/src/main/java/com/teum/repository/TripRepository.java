package com.teum.repository;
import com.teum.model.Trip;
import java.util.*;
public interface TripRepository {
  List<Trip> listByOwner(String userId);
  Optional<Trip> byOwnerAndId(String userId,String id);
  void insert(Trip trip);
  void update(Trip trip);
  boolean delete(String userId,String id);
  void deleteByOwner(String userId);
}
