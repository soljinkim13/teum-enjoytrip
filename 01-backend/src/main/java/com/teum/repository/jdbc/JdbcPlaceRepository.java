package com.teum.repository.jdbc;
import java.sql.*;
import java.util.*;
/** Returns TourAPI-compatible raw fields; the browser keeps its existing Place contract. */
public final class JdbcPlaceRepository implements com.teum.repository.PlaceRepository {
  private final JdbcConnection db;
  public JdbcPlaceRepository(JdbcConnection db){this.db=db;}
  public List<Map<String,Object>> regions(Integer sido){
    String sql=sido==null?"SELECT sido_code,sido_name FROM sidos ORDER BY no":"SELECT gugun_code,gugun_name FROM guguns WHERE sido_code=? ORDER BY gugun_name,no";
    try(var c=db.open();var p=c.prepareStatement(sql)){
      if(sido!=null)p.setInt(1,sido);var out=new ArrayList<Map<String,Object>>();
      try(var r=p.executeQuery()){while(r.next())out.add(Map.of("code",r.getString(1),"name",Objects.toString(r.getString(2),"")));}return out;
    }catch(SQLException e){throw JdbcConnection.failure(e);}
  }
  private static Map<String,Object> row(ResultSet r)throws SQLException{
    var m=new LinkedHashMap<String,Object>();
    String[][] fields={{"no","attractionNo"},{"content_id","contentid"},{"title","title"},{"content_type_id","contenttypeid"},{"area_code","areacode"},{"si_gun_gu_code","sigungucode"},{"first_image1","firstimage"},{"first_image2","firstimage2"},{"latitude","mapy"},{"longitude","mapx"},{"tel","tel"},{"addr1","addr1"},{"addr2","addr2"},{"homepage","homepage"},{"overview","overview"}};
    for(String[] f:fields)m.put(f[1],r.getObject(f[0]));m.put("source","database");return m;
  }
  public Map<String,Object> detail(int contentId){
    try(var c=db.open();var p=c.prepareStatement("SELECT * FROM attractions WHERE content_id=?")){
      p.setInt(1,contentId);try(var r=p.executeQuery()){return r.next()?row(r):null;}
    }catch(SQLException e){throw JdbcConnection.failure(e);}
  }
  public List<Map<String,Object>> search(Integer area,Integer gugun,Integer type,String keyword,int page,int size,Double lat,Double lng,double radius){
    var params=new ArrayList<Object>();
    boolean nearby=lat!=null;
    String sql="SELECT attractions.*";
    if(nearby){
      sql+=",6371000*ACOS(LEAST(1,GREATEST(-1,SIN(RADIANS(?))*SIN(RADIANS(latitude))+COS(RADIANS(?))*COS(RADIANS(latitude))*COS(RADIANS(longitude-?))))) AS distance_m";
      params.add(lat);params.add(lat);params.add(lng);
    }
    sql+=" FROM attractions WHERE content_id IS NOT NULL";
    if(area!=null){sql+=" AND area_code=?";params.add(area);}
    if(gugun!=null){sql+=" AND si_gun_gu_code=?";params.add(gugun);}
    if(type!=null){sql+=" AND content_type_id=?";params.add(type);}
    if(!keyword.isBlank()){sql+=" AND LOCATE(?,title)>0";params.add(keyword);}
    if(nearby){
      double delta=radius/111000.0;
      sql+=" AND latitude BETWEEN ? AND ? AND longitude BETWEEN -180 AND 180";
      params.add(Math.max(-90,lat-delta));params.add(Math.min(90,lat+delta));
      sql+=" HAVING distance_m<=? ORDER BY distance_m,no";params.add(radius);
    }else sql+=" ORDER BY title,no";
    sql+=" LIMIT ? OFFSET ?";params.add(size);params.add((page-1)*size);
    try(var c=db.open();var p=c.prepareStatement(sql)){
      for(int i=0;i<params.size();i++)p.setObject(i+1,params.get(i));
      var out=new ArrayList<Map<String,Object>>();try(var r=p.executeQuery()){
        while(r.next()){var item=row(r);if(nearby)item.put("distance",r.getDouble("distance_m"));out.add(item);}
      }return out;
    }catch(SQLException e){throw JdbcConnection.failure(e);}
  }
}
