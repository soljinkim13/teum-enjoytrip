package com.teum.repository.jdbc;
import com.teum.repository.TripRepository;
import com.teum.model.Trip;
import com.teum.util.Json;
import java.sql.*;
import java.util.*;
public final class JdbcTripRepository implements TripRepository {
  private final JdbcConnection db;
  public JdbcTripRepository(JdbcConnection db){this.db=db;}
  @SuppressWarnings("unchecked")private static Trip row(ResultSet r)throws SQLException{return new Trip(r.getString("id"),r.getString("user_id"),r.getString("created_at"),r.getString("updated_at"),
    (Map<String,Object>)Json.parse(r.getString("planner_input")),(Map<String,Object>)Json.parse(r.getString("plan_snapshot")),r.getInt("schema_version"));}
  public List<Trip> listByOwner(String owner){List<Trip> out=new ArrayList<>();try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT * FROM trips WHERE user_id=? ORDER BY created_at DESC")){
    p.setString(1,owner);try(ResultSet r=p.executeQuery()){while(r.next())out.add(row(r));}return out;
  }catch(SQLException e){throw JdbcConnection.failure(e);}}
  public Optional<Trip> byOwnerAndId(String owner,String id){try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT * FROM trips WHERE user_id=? AND id=?")){
    p.setString(1,owner);p.setString(2,id);try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(row(r)):Optional.empty();}
  }catch(SQLException e){throw JdbcConnection.failure(e);}}
  private static void stops(Connection c,Trip t)throws SQLException{
    // Stops are denormalized from the versioned snapshot so future SQL queries can use day/order.
    Object raw=t.plan().get("places");if(!(raw instanceof List<?> places))return;
    try(PreparedStatement p=c.prepareStatement("INSERT INTO trip_stops(id,trip_id,day_number,visit_order,place_external_id,place_title,latitude,longitude,attraction_no) VALUES(?,?,?,?,?,?,?,?,(SELECT no FROM attractions WHERE content_id=?))")){
      int i=0;for(Object item:places){if(!(item instanceof Map<?,?> entry))continue;Object nested=entry.get("place");Map<?,?> place=nested instanceof Map<?,?> pm?pm:entry;
        p.setString(1,UUID.randomUUID().toString());p.setString(2,t.id());p.setInt(3,number(entry.get("day"),1));p.setInt(4,++i);
        String externalId=str(place.get("contentId")!=null?place.get("contentId"):place.get("id"));
        p.setString(5,externalId);p.setString(6,str(place.get("title")));nullableDouble(p,7,place.get("lat"));nullableDouble(p,8,place.get("lng"));
        try{p.setInt(9,Integer.parseInt(externalId));}catch(NumberFormatException e){p.setNull(9,Types.INTEGER);}p.addBatch();
      }p.executeBatch();
    }
  }
  private static String str(Object o){return o==null?"":String.valueOf(o);}
  private static int number(Object o,int fallback){return o instanceof Number n?n.intValue():fallback;}
  private static void nullableDouble(PreparedStatement p,int index,Object o)throws SQLException{if(o instanceof Number n)p.setDouble(index,n.doubleValue());else p.setNull(index,Types.DOUBLE);}
  public void insert(Trip t){try(Connection c=db.open()){c.setAutoCommit(false);try{
    try(PreparedStatement p=c.prepareStatement("INSERT INTO trips(id,user_id,created_at,updated_at,planner_input,plan_snapshot,schema_version) VALUES(?,?,?,?,?,?,?)")){
      p.setString(1,t.id());p.setString(2,t.ownerUserId());p.setString(3,t.createdAt());p.setString(4,t.updatedAt());p.setString(5,Json.stringify(t.plannerInput()));p.setString(6,Json.stringify(t.plan()));p.setInt(7,t.schemaVersion());p.executeUpdate();}
    stops(c,t);c.commit();}catch(Exception e){c.rollback();throw e;}
  }catch(Exception e){throw new IllegalStateException("Trip insert failed",e);}}
  public void update(Trip t){try(Connection c=db.open()){c.setAutoCommit(false);try{
    try(PreparedStatement p=c.prepareStatement("UPDATE trips SET updated_at=?,planner_input=?,plan_snapshot=?,schema_version=? WHERE id=? AND user_id=?")){
      p.setString(1,t.updatedAt());p.setString(2,Json.stringify(t.plannerInput()));p.setString(3,Json.stringify(t.plan()));p.setInt(4,t.schemaVersion());p.setString(5,t.id());p.setString(6,t.ownerUserId());if(p.executeUpdate()!=1)throw new SQLException("Trip no longer exists");}
    try(PreparedStatement p=c.prepareStatement("DELETE FROM trip_stops WHERE trip_id=?")){p.setString(1,t.id());p.executeUpdate();}stops(c,t);c.commit();
  }catch(Exception e){c.rollback();throw e;}}catch(Exception e){throw new IllegalStateException("Trip update failed",e);}}
  public boolean delete(String owner,String id){try(Connection c=db.open();PreparedStatement p=c.prepareStatement("DELETE FROM trips WHERE user_id=? AND id=?")){p.setString(1,owner);p.setString(2,id);return p.executeUpdate()>0;}catch(SQLException e){throw JdbcConnection.failure(e);}}
  public void deleteByOwner(String owner){try(Connection c=db.open();PreparedStatement p=c.prepareStatement("DELETE FROM trips WHERE user_id=?")){p.setString(1,owner);p.executeUpdate();}catch(SQLException e){throw JdbcConnection.failure(e);}}
}
