package com.teum.repository.jdbc;
import com.teum.repository.PreferenceRepository;
import java.sql.*;
import java.util.*;
public final class JdbcPreferenceRepository implements PreferenceRepository {
  private final JdbcConnection db;
  private static final String[] COLUMNS={"survey_version","completed","preference_mode","pace","travel_tolerance","walking_tolerance","discovery_style","environment_preference","atmosphere_preference","food_importance","cafe_importance","rest_importance","created_at","updated_at"};
  private static final String[] KEYS={"surveyVersion","completed","preferenceMode","pace","travelTolerance","walkingTolerance","discoveryStyle","environmentPreference","atmospherePreference","foodImportance","cafeImportance","restImportance","createdAt","updatedAt"};
  public JdbcPreferenceRepository(JdbcConnection db){this.db=db;}
  private Map<String,Object> read(Connection c,String owner)throws SQLException{
    var result=new LinkedHashMap<String,Object>();
    try(var p=c.prepareStatement("SELECT * FROM user_preferences WHERE user_id=?")){
      p.setString(1,owner);try(var r=p.executeQuery()){
        if(!r.next())return null;
        for(int i=0;i<COLUMNS.length;i++)result.put(KEYS[i],r.getObject(COLUMNS[i]));
        result.put("completed",r.getBoolean("completed"));
      }
    }
    var weights=new LinkedHashMap<String,Object>();
    try(var p=c.prepareStatement("SELECT category_code,weight FROM user_preference_categories WHERE user_id=? ORDER BY category_code")){
      p.setString(1,owner);try(var r=p.executeQuery()){while(r.next())weights.put(r.getString(1),r.getDouble(2));}
    }
    result.put("categoryWeights",weights);return result;
  }
  public Map<String,Object> get(String owner){
    try(var c=db.open()){c.setAutoCommit(false);try{var result=read(c,owner);c.commit();return result;}catch(SQLException e){c.rollback();throw e;}}
    catch(SQLException e){throw JdbcConnection.failure(e);}
  }
  public Map<String,Object> save(String owner,Map<String,Object> preference){
    String columns=String.join(",",COLUMNS);
    var updates=new ArrayList<String>();for(String col:COLUMNS)if(!col.equals("created_at"))updates.add(col+"=?");
    String sql="INSERT INTO user_preferences(user_id,"+columns+") VALUES("+String.join(",",Collections.nCopies(15,"?"))+") ON DUPLICATE KEY UPDATE "+String.join(",",updates);
    try(var c=db.open()){c.setAutoCommit(false);try{
      try(var p=c.prepareStatement(sql)){
        int i=1;p.setString(i++,owner);for(String key:KEYS)p.setObject(i++,preference.get(key));
        for(String key:KEYS)if(!key.equals("createdAt"))p.setObject(i++,preference.get(key));
        p.executeUpdate();
      }
      try(var p=c.prepareStatement("DELETE FROM user_preference_categories WHERE user_id=?")){p.setString(1,owner);p.executeUpdate();}
      try(var p=c.prepareStatement("INSERT INTO user_preference_categories(user_id,category_code,weight) VALUES(?,?,?)")){
        for(var entry:((Map<?,?>)preference.get("categoryWeights")).entrySet()){
          p.setString(1,owner);p.setString(2,(String)entry.getKey());p.setDouble(3,((Number)entry.getValue()).doubleValue());p.addBatch();
        }p.executeBatch();
      }
      var result=read(c,owner);c.commit();return result;
    }catch(SQLException e){c.rollback();throw e;}}
    catch(SQLException e){throw JdbcConnection.failure(e);}
  }
  public void delete(String owner){try(var c=db.open();var p=c.prepareStatement("DELETE FROM user_preferences WHERE user_id=?")){p.setString(1,owner);p.executeUpdate();}catch(SQLException e){throw JdbcConnection.failure(e);}}
}
