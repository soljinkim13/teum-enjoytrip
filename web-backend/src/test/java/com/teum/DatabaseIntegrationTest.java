package com.teum;
import com.teum.repository.jdbc.*;
import com.teum.service.*;
import com.teum.model.*;
import java.sql.*;
import java.util.*;
/** Real MySQL integration checks. Creates UUID-scoped fixture users and always removes them. */
public final class DatabaseIntegrationTest {
  private static int checks;
  private static void check(boolean value,String name){checks++;if(!value)throw new AssertionError(name);}
  private static Map<String,String[]> query(String... pairs){var q=new HashMap<String,String[]>();for(int i=0;i<pairs.length;i+=2)q.put(pairs[i],new String[]{pairs[i+1]});return q;}
  private static boolean invalid(Runnable task){try{task.run();return false;}catch(ServiceError e){return e.status==400;}}
  private static long count(JdbcConnection db,String sql,String owner)throws SQLException{
    try(var c=db.open();var p=c.prepareStatement(sql)){p.setString(1,owner);try(var r=p.executeQuery()){r.next();return r.getLong(1);}}
  }
  public static void main(String[] args)throws Exception{
    var db=new JdbcConnection(System.getenv("TEUM_DB_URL"),System.getenv("TEUM_DB_USER"),System.getenv("TEUM_DB_PASSWORD"));
    var usersRepo=new JdbcUserRepository(db);var users=new UserService(usersRepo);
    var preferences=new PreferenceService(new JdbcPreferenceRepository(db));var trips=new TripService(new JdbcTripRepository(db));
    var places=new PlaceService(new JdbcPlaceRepository(db));var created=new ArrayList<String>();
    try{
      check(places.regions().size()==17,"17 regions");
      check(places.subregions("1").stream().anyMatch(r->r.get("name").equals("강남구")),"Korean region encoding");
      var local=places.search(query("areaCode","1","sigunguCode","1","contentTypeId","39","size","10"));
      check(!local.isEmpty(),"filtered DB results");
      check(local.stream().allMatch(r->((Number)r.get("areacode")).intValue()==1&&((Number)r.get("sigungucode")).intValue()==1&&((Number)r.get("contenttypeid")).intValue()==39),"composite region and type filter");
      check(places.search(query("keyword","' OR 1=1 --")).isEmpty(),"parameterized keyword");
      var nearby=places.search(query("lat","37.5665","lng","126.9780","radius","2000","size","25"));
      check(!nearby.isEmpty()&&nearby.stream().allMatch(r->((Number)r.get("distance")).doubleValue()<=2000),"radius filter");
      check(invalid(()->places.search(query("page","0"))),"invalid page");
      check(invalid(()->places.search(query("lat","NaN","lng","126"))),"invalid coordinate");
      check(invalid(()->places.search(query("sigunguCode","1"))),"region required");
      var first=nearby.getFirst();check(places.detail(String.valueOf(first.get("contentid"))).get("title").equals(first.get("title")),"DB detail");
      String stamp=UUID.randomUUID().toString();
      User a=users.register("db-a-"+stamp+"@example.com","db-test-password-111","DB 검증 A");created.add(a.id());
      User b=users.register("db-b-"+stamp+"@example.com","db-test-password-222","DB 검증 B");created.add(b.id());
      check(users.login(a.email(),"db-test-password-111").id().equals(a.id()),"real DB login");
      var preference=preferences.save(a.id(),Map.of("pace",0.2,"categoryWeights",Map.of("cafe",0.9),"createdAt","forged"));
      check(!preference.get("createdAt").equals("forged"),"server timestamps");
      check(((Number)preference.get("pace")).doubleValue()==0.2,"preference values");
      check(preferences.get(b.id())==null,"preferences isolated by owner");
      check(count(db,"SELECT COUNT(*) FROM user_preference_categories WHERE user_id=?",a.id())==9,"nine normalized category rows");
      var next=preferences.save(a.id(),Map.of("pace",0.8,"preferenceMode","neutral"));
      check(next.get("createdAt").equals(preference.get("createdAt")),"creation time preserved");
      check(((Number)new PreferenceService(new JdbcPreferenceRepository(db)).get(a.id()).get("pace")).doubleValue()==0.8,"fresh repository reads persisted preference");
      check(invalid(()->preferences.save(a.id(),Map.of("pace",2))),"score validation");
      check(invalid(()->preferences.save(a.id(),Map.of("walkingTolerance","unlimited"))),"enum validation");
      check(invalid(()->preferences.save(a.id(),Map.of("surveyVersion",1.5))),"integer version validation");
      var place=Map.of("id",String.valueOf(first.get("contentid")),"title",first.get("title"),"lat",37.5665,"lng",126.978);
      var plan=Map.<String,Object>of("title","검증 일정","places",List.of(Map.of("day",1,"place",place),Map.of("day",2,"place",Map.of("id","external-only","title","외부 장소"))));
      Trip t=trips.create(a.id(),Map.of("plannerInput",Map.of("tripSpan","overnight"),"plan",plan,"ownerUserId",b.id()));
      check(new TripService(new JdbcTripRepository(db)).get(a.id(),t.id()).plan().get("title").equals("검증 일정"),"fresh repository reads persisted snapshot");
      check(trips.list(b.id()).isEmpty(),"trip owner isolation");
      check(count(db,"SELECT COUNT(*) FROM trip_stops WHERE trip_id=?",t.id())==2,"two day stops");
      check(count(db,"SELECT COUNT(*) FROM trip_stops WHERE trip_id=? AND attraction_no IS NOT NULL",t.id())==1,"optional attraction FK");
      check(count(db,"SELECT COUNT(*) FROM trip_stops WHERE trip_id=? AND day_number=2",t.id())==1,"second day");
      var badPlan=Map.<String,Object>of("title","rollback","places",List.of(Map.of("title","x".repeat(600))));
      try{trips.update(a.id(),t.id(),Map.of("plan",badPlan));throw new AssertionError("expected DB failure");}catch(IllegalStateException expected){checks++;}
      check(trips.get(a.id(),t.id()).plan().get("title").equals("검증 일정"),"snapshot rollback");
      check(count(db,"SELECT COUNT(*) FROM trip_stops WHERE trip_id=?",t.id())==2,"stop rollback");
      try{trips.create(a.id(),Map.of("plannerInput",Map.of(),"plan",badPlan));throw new AssertionError("expected insert failure");}catch(IllegalStateException expected){checks++;}
      check(trips.list(a.id()).size()==1,"no partial trip insert");
      var resets=new JdbcResetTokenRepository(db);String hash="a"+UUID.randomUUID().toString().replace("-","");
      resets.put(hash,a.id(),System.currentTimeMillis()+60000);
      check(a.id().equals(resets.consume(hash,System.currentTimeMillis())),"reset token consume");
      check(resets.consume(hash,System.currentTimeMillis())==null,"reset token single-use");
      users.delete(a.id(),"db-test-password-111");
      check(trips.list(a.id()).isEmpty()&&preferences.get(a.id())==null,"user delete cascade");
      check(count(db,"SELECT COUNT(*) FROM user_preference_categories WHERE user_id=?",a.id())==0,"category delete cascade");
      System.out.println("MYSQL INTEGRATION PASS ("+checks+" checks)");
    }finally{for(String id:created)usersRepo.delete(id);}
  }
}
