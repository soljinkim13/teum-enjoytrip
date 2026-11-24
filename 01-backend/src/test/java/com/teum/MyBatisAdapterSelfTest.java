package com.teum;

import com.teum.mapper.*;
import com.teum.model.*;
import com.teum.repository.mybatis.*;
import org.springframework.dao.DuplicateKeyException;
import java.util.*;

/** Offline adapter tests: fake Mapper interfaces, no Spring context or SQL engine. */
public final class MyBatisAdapterSelfTest {
    private static int checks;
    private static void check(boolean ok, String label) {
        checks++;
        if (!ok) throw new AssertionError(label);
    }
    private static void eq(Object expected, Object actual, String label) {
        check(Objects.equals(expected,actual), label+" expected="+expected+" actual="+actual);
    }

    private static final class Users implements UserMapper {
        final Map<String,User> records = new LinkedHashMap<>();
        Map<String,Object> last;
        boolean duplicate;
        @Override public User byId(String id) {return records.get(id);}
        @Override public User byEmail(String email) {return records.values().stream().filter(u->u.email().equals(email)).findFirst().orElse(null);}
        private User from(Map<String,Object> row) {
            return new User((String)row.get("id"),(String)row.get("email"),(String)row.get("passwordHash"),
                (String)row.get("nickname"),(String)row.get("status"),(String)row.get("createdAt"),(String)row.get("updatedAt"));
        }
        @Override public int insert(Map<String,Object> row) {
            if(duplicate) throw new DuplicateKeyException("Duplicate user email");
            last=new LinkedHashMap<>(row);records.put((String)row.get("id"),from(row));return 1;
        }
        @Override public int update(Map<String,Object> row) {
            if(duplicate) throw new DuplicateKeyException("Duplicate user email");
            last=new LinkedHashMap<>(row);records.put((String)row.get("id"),from(row));return 1;
        }
        @Override public int delete(String id) {return records.remove(id)==null?0:1;}
    }

    private static final class Trips implements TripMapper {
        final Map<String,Map<String,Object>> data=new LinkedHashMap<>();
        final Map<String,List<Map<String,Object>>> stops=new LinkedHashMap<>();
        private static Map<String,Object> sqlRow(Map<String,Object> in) {
            Map<String,Object> result=new LinkedHashMap<>();
            for(String[] keys:new String[][]{{"id","id"},{"userId","user_id"},{"createdAt","created_at"},
                {"updatedAt","updated_at"},{"plannerInput","planner_input"},{"planSnapshot","plan_snapshot"},
                {"schemaVersion","schema_version"}})result.put(keys[1],in.get(keys[0]));
            return result;
        }
        @Override public List<Map<String,Object>> list(String owner) {
            return data.values().stream().filter(r->owner.equals(r.get("userId"))).map(Trips::sqlRow).toList();
        }
        @Override public Map<String,Object> find(String owner,String id) {
            var trip=data.get(id);return trip!=null&&owner.equals(trip.get("userId"))?sqlRow(trip):null;
        }
        @Override public int insert(Map<String,Object> trip) {
            data.put((String)trip.get("id"),new LinkedHashMap<>(trip));return 1;
        }
        @Override public int update(Map<String,Object> trip) {
            String id=(String)trip.get("id");if(!data.containsKey(id))return 0;
            data.put(id,new LinkedHashMap<>(trip));return 1;
        }
        @Override public int delete(String owner,String id) {
            if(find(owner,id)==null)return 0;data.remove(id);stops.remove(id);return 1;
        }
        @Override public int deleteByOwner(String owner) {
            int n=0;for(var it=data.entrySet().iterator();it.hasNext();){var e=it.next();
                if(owner.equals(e.getValue().get("userId"))){stops.remove(e.getKey());it.remove();n++;}}
            return n;
        }
        @Override public int deleteStops(String id) {return stops.remove(id)==null?0:1;}
        @Override public int insertStop(Map<String,Object> stop) {
            stops.computeIfAbsent((String)stop.get("tripId"),ignored->new ArrayList<>()).add(new LinkedHashMap<>(stop));return 1;
        }
    }

    private static final class Preferences implements PreferenceMapper {
        final Map<String,Map<String,Object>> data=new HashMap<>();
        final Map<String,Map<String,Double>> weights=new HashMap<>();
        @Override public Map<String,Object> get(String id) {return data.get(id);}
        @Override public List<Map<String,Object>> weights(String id) {
            return weights.getOrDefault(id,Map.of()).entrySet().stream().map(e->Map.<String,Object>of("categoryCode",e.getKey(),"weight",e.getValue())).toList();
        }
        @Override public int upsert(String id,Map<String,Object> p) {
            data.put(id,new LinkedHashMap<>(p));return 1;
        }
        @Override public int deleteWeights(String id) {weights.remove(id);return 1;}
        @Override public int insertWeight(String id,String category,double weight) {
            weights.computeIfAbsent(id,k->new LinkedHashMap<>()).put(category,weight);return 1;
        }
        @Override public int delete(String id) {weights.remove(id);return data.remove(id)==null?0:1;}
    }

    private static final class Places implements PlaceMapper {
        Double latMin,latMax;int limit,offset;
        @Override public List<Map<String,Object>> regions(Integer sido) {return List.of(Map.of("code","1","name","서울"));}
        @Override public Map<String,Object> detail(int contentId) {return Map.of("contentid",contentId,"title","장소");}
        @Override public List<Map<String,Object>> search(Integer area,Integer gugun,Integer type,String keyword,
               int size,int offset,Double lat,Double lng,double radius,Double latMin,Double latMax) {
            this.latMin=latMin;this.latMax=latMax;this.limit=size;this.offset=offset;
            return List.of(Map.of("title","장소"));
        }
    }

    private static final class Tokens implements ResetTokenMapper {
        final Map<String,String> owners=new HashMap<>();final Map<String,Long> expires=new HashMap<>();
        @Override public int put(String hash,String userId,long expiry) {owners.put(hash,userId);expires.put(hash,expiry);return 1;}
        @Override public String validOwnerForUpdate(String hash,long now) {return expires.getOrDefault(hash,0L)>now?owners.get(hash):null;}
        @Override public int delete(String hash) {expires.remove(hash);return owners.remove(hash)==null?0:1;}
    }

    public static void main(String[] args) {
        Users users=new Users();MyBatisUserRepository u=new MyBatisUserRepository(users);
        User original=new User("u1","sample@example.com","hash123","원본","active","2026-a","2026-a");
        u.insert(original);
        eq("u1",users.last.get("id"),"user id binding");
        eq("hash123",users.last.get("passwordHash"),"user password binding");
        eq("2026-a",users.last.get("createdAt"),"user time binding");
        eq(7,users.last.size(),"user columns mapped");
        eq("원본",u.byEmail("sample@example.com").orElseThrow().nickname(),"user fetch");
        User changed=original.updated("next@example.com","수정","2026-b");u.update(changed);
        eq("next@example.com",users.last.get("email"),"user update email");
        eq("2026-b",users.last.get("updatedAt"),"user updatedAt");
        users.duplicate=true;
        try {u.insert(original);throw new AssertionError("expected duplicate error");}
        catch(IllegalStateException ex) {eq("duplicate_email",ex.getMessage(),"user duplicate normalized");}
        users.duplicate=false;u.delete("u1");check(u.byId("u1").isEmpty(),"user delete");

        Trips store=new Trips();MyBatisTripRepository t=new MyBatisTripRepository(store);
        Map<String,Object> p1=new LinkedHashMap<>();p1.put("day",2);p1.put("place",Map.of("contentId","1234","title","서울숲","lat",37.5,"lng",127.0));
        Map<String,Object> p2=new LinkedHashMap<>();p2.put("day",1);p2.put("place",Map.of("id","ext-1","title","바다"));
        Trip trip=new Trip("t1","owner1","2026-c","2026-d",Map.of("planKind","single"),Map.of("title","테스트","places",List.of(p1,p2)),1);
        t.insert(trip);
        eq("owner1",t.byOwnerAndId("owner1","t1").orElseThrow().ownerUserId(),"trip owner read");
        check(t.byOwnerAndId("other","t1").isEmpty(),"trip cross-owner denied");
        eq(2,t.listByOwner("owner1").get(0).plan().get("places") instanceof List<?> list?list.size():-1,"trip JSON read");
        eq(2,store.stops.get("t1").size(),"trip stops inserted");
        eq(1234,store.stops.get("t1").get(0).get("contentId"),"numeric content id");
        eq(null,store.stops.get("t1").get(1).get("contentId"),"external ID without attraction");
        eq(2,store.stops.get("t1").get(0).get("day"),"stop day from plan");
        eq(37.5,store.stops.get("t1").get(0).get("lat"),"stop latitude");
        eq(1,store.stops.get("t1").get(0).get("visitOrder"),"stop order");
        Trip updated=new Trip("t1","owner1","2026-c","2026-e",Map.of(),Map.of("title","수정","places",List.of(p2)),1);
        t.update(updated);
        eq(1,store.stops.get("t1").size(),"stops replaced on update");
        eq("수정",t.byOwnerAndId("owner1","t1").orElseThrow().plan().get("title"),"updated plan");
        try{t.update(new Trip("missing","owner1","2026-c","2026-e",Map.of(),Map.of("places",List.of()),1));
            throw new AssertionError("expected missing trip exception");}
        catch(IllegalStateException expected) {check(true,"missing trip update rejected");}
        check(!t.delete("other","t1"),"cross-owner delete denied");
        check(t.delete("owner1","t1"),"owner delete");
        check(t.listByOwner("owner1").isEmpty(),"trip deletion visible");

        Preferences prefs=new Preferences();MyBatisPreferenceRepository r=new MyBatisPreferenceRepository(prefs);
        Map<String,Object> pref=new LinkedHashMap<>();pref.put("completed",true);pref.put("pace",0.4);
        pref.put("categoryWeights",Map.of("nature",0.8,"cafe",0.5));
        Map<String,Object> saved=r.save("owner1",pref);
        eq(true,saved.get("completed"),"preference boolean");
        eq(0.8,((Map<?,?>)saved.get("categoryWeights")).get("nature"),"category weight stored");
        eq(2,prefs.weights.get("owner1").size(),"category weights count");
        pref.put("categoryWeights",Map.of("culture",0.2));r.save("owner1",pref);
        check(!prefs.weights.get("owner1").containsKey("nature"),"old weights cleared on update");
        r.delete("owner1");eq(null,r.get("owner1"),"preference delete");

        Places places=new Places();MyBatisPlaceRepository placeRepo=new MyBatisPlaceRepository(places);
        eq("1",placeRepo.regions(null).get(0).get("code"),"regions delegating");
        eq(1234,placeRepo.detail(1234).get("contentid"),"detail delegating");
        placeRepo.search(1,2,3,"테스트",3,10,89.9,127.1,100000);
        eq(20,places.offset,"pagination stable offset");
        eq(10,places.limit,"pagination limit");
        check(places.latMax<=90.0,"latitude max clamped");
        placeRepo.search(null,null,null,"",1,3,null,null,1);
        eq(null,places.latMin,"non-geo latitude omitted");

        Tokens rawTokens=new Tokens();MyBatisResetTokenRepository tokenRepo=new MyBatisResetTokenRepository(rawTokens);
        tokenRepo.put("hash1","u1",200L);
        eq("u1",tokenRepo.consume("hash1",100L),"reset token consumed");
        eq(null,tokenRepo.consume("hash1",100L),"reset token one-time");
        tokenRepo.put("hash2","u1",100L);
        eq(null,tokenRepo.consume("hash2",101L),"expired token rejected");

        System.out.println("MYBATIS ADAPTER OFFLINE TEST: PASS ("+checks+" assertions; SQL and Spring proxy NOT executed)");
    }
}
