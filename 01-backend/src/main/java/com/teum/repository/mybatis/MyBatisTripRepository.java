package com.teum.repository.mybatis;

import com.teum.mapper.TripMapper;
import com.teum.model.Trip;
import com.teum.repository.TripRepository;
import com.teum.util.Json;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class MyBatisTripRepository implements TripRepository {
    private final TripMapper mapper;
    public MyBatisTripRepository(TripMapper mapper) { this.mapper=mapper; }

    @SuppressWarnings("unchecked")
    private static Trip toTrip(Map<String,Object> record) {
        return new Trip(String.valueOf(record.get("id")),String.valueOf(record.get("user_id")),
          String.valueOf(record.get("created_at")),String.valueOf(record.get("updated_at")),
          (Map<String,Object>)Json.parse(String.valueOf(record.get("planner_input"))),
          (Map<String,Object>)Json.parse(String.valueOf(record.get("plan_snapshot"))),
          ((Number)record.get("schema_version")).intValue());
    }
    private static Map<String,Object> values(Trip trip) {
        Map<String,Object> row=new LinkedHashMap<>();
        row.put("id",trip.id());row.put("userId",trip.ownerUserId());
        row.put("createdAt",trip.createdAt());row.put("updatedAt",trip.updatedAt());
        row.put("plannerInput",Json.stringify(trip.plannerInput()));
        row.put("planSnapshot",Json.stringify(trip.plan()));row.put("schemaVersion",trip.schemaVersion());
        return row;
    }
    @Override public List<Trip> listByOwner(String owner) {
        return mapper.list(owner).stream().map(MyBatisTripRepository::toTrip).toList();
    }
    @Override public Optional<Trip> byOwnerAndId(String owner,String id) {
        return Optional.ofNullable(mapper.find(owner,id)).map(MyBatisTripRepository::toTrip);
    }
    private static String str(Object value) { return value==null?"":String.valueOf(value); }
    private static int day(Object value) { return value instanceof Number n?n.intValue():1; }
    private static Double coordinate(Object value) {
        return value instanceof Number number?number.doubleValue():null;
    }
    private void saveStops(Trip trip) {
        Object raw=trip.plan().get("places");
        if(!(raw instanceof List<?> places))return;
        int order=0;
        for(Object item:places) {
            if(!(item instanceof Map<?,?> entry))continue;
            Object nested=entry.get("place");
            Map<?,?> place=nested instanceof Map<?,?> m?m:entry;
            Object id=place.get("contentId")!=null?place.get("contentId"):place.get("id");
            String externalId=str(id);
            Integer contentId=null;
            try { contentId=Integer.valueOf(externalId); } catch(NumberFormatException ignored) {}
            Map<String,Object> stop=new LinkedHashMap<>();
            stop.put("id",UUID.randomUUID().toString());stop.put("tripId",trip.id());
            stop.put("day",day(entry.get("day")));stop.put("visitOrder",++order);
            stop.put("externalId",externalId);stop.put("title",str(place.get("title")));
            stop.put("lat",coordinate(place.get("lat")));stop.put("lng",coordinate(place.get("lng")));
            stop.put("contentId",contentId);
            mapper.insertStop(stop);
        }
    }
    @Transactional
    @Override public void insert(Trip trip) {
        mapper.insert(values(trip));saveStops(trip);
    }
    @Transactional
    @Override public void update(Trip trip) {
        if(mapper.update(values(trip))!=1)throw new IllegalStateException("Trip no longer exists");
        mapper.deleteStops(trip.id());saveStops(trip);
    }
    @Override public boolean delete(String owner,String id) { return mapper.delete(owner,id)>0; }
    @Override public void deleteByOwner(String owner) { mapper.deleteByOwner(owner); }
}
