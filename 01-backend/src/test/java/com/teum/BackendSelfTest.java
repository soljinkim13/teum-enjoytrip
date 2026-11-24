package com.teum;
import com.teum.model.*;
import com.teum.service.*;
import com.teum.repository.memory.*;
import com.teum.util.Json;
import java.util.*;
/** Dependency-free core integration tests: javac and java (no database required). */
public class BackendSelfTest {
  static int assertions=0;
  static void check(boolean ok,String name){assertions++;if(!ok)throw new AssertionError(name);}
  static boolean error(Runnable task,int status){try{task.run();return false;}catch(ServiceError e){return e.status==status;}}
  public static void main(String[] args){
    MemoryUserRepository userRepo=new MemoryUserRepository();
    UserService u=new UserService(userRepo);
    TripService trips=new TripService(new MemoryTripRepository());
    User a=u.register("  ONE@EXAMPLE.COM  ","correct-password-111","첫 여행자");
    User b=u.register("two@example.com","correct-password-222","두 번째");
    check("one@example.com".equals(a.email()),"email normalized");
    check(!a.publicData().containsKey("passwordHash"),"hash excluded from user DTO");
    check(u.login("one@example.com","correct-password-111").id().equals(a.id()),"login");
    check(error(()->u.login("one@example.com","incorrect"),401),"bad password");
    check(error(()->u.register("one@example.com","correct-password-222","중복"),409),"email unique");
    check(error(()->u.update(b.id(),"one@example.com","중복"),409),"update duplicate email");
    User updated=u.update(a.id(),"changed@example.com","새 이름");
    check(a.id().equals(updated.id()),"stable user ID");
    check(u.login("changed@example.com","correct-password-111").id().equals(a.id()),"login after email change");
    Map<String,Object> plan=new LinkedHashMap<>();plan.put("title","서울 여행");plan.put("places",List.of(Map.of("day",1,"place",Map.of("title","광화문","lat",37.57,"lng",126.97))));
    Map<String,Object> input=Map.of("tripSpan","day");
    Trip t=trips.create(a.id(),Map.of("plannerInput",input,"plan",plan,"ownerUserId",b.id()));
    check(t.ownerUserId().equals(a.id()),"client-supplied owner ignored");
    check(trips.list(a.id()).size()==1,"owner list");
    check(trips.list(b.id()).isEmpty(),"no cross-user list");
    check(error(()->trips.get(b.id(),t.id()),404),"no cross-user read");
    check(error(()->trips.update(b.id(),t.id(),Map.of("plan",plan)),404),"no cross-user update");
    check(error(()->trips.delete(b.id(),t.id()),404),"no cross-user delete");
    Trip changed=trips.update(a.id(),t.id(),Map.of("plan",Map.of("title","서울 일정 변경","places",List.of())));
    check(changed.id().equals(t.id())&&changed.createdAt().equals(t.createdAt()),"id and creation unchanged on update");
    check(changed.plan().get("title").equals("서울 일정 변경"),"plan updated");
    check(trips.get(a.id(),t.id()).schemaVersion()==1,"snapshot schema version");
    check(Json.parse(Json.stringify(t.publicData())) instanceof Map,"snapshot codec");
    check(error(()->u.changePassword(a.id(),"wrong","changed-password-111"),403),"old password mandatory");
    u.changePassword(a.id(),"correct-password-111","changed-password-111");
    check(error(()->u.login("changed@example.com","correct-password-111"),401),"old password invalid");
    check(u.login("changed@example.com","changed-password-111").id().equals(a.id()),"new password works");
    check(error(()->u.delete(a.id(),"wrong"),403),"delete password mandatory");
    String[] mailToken={null};
    PasswordResetService reset=new PasswordResetService(userRepo,new MemoryResetTokenRepository(),(email,token)->{mailToken[0]=token;});
    reset.request("two@example.com");
    check(mailToken[0]!=null&&mailToken[0].length()>40,"reset token generated");
    reset.confirm(mailToken[0],"new-password-for-b");
    check(u.login("two@example.com","new-password-for-b").id().equals(b.id()),"reset changed password");
    check(error(()->reset.confirm(mailToken[0],"yet-another-password"),400),"reset token single-use");
    u.delete(a.id(),"changed-password-111");trips.deleteAll(a.id());
    check(error(()->u.get(a.id()),401),"deleted user inaccessible");
    check(trips.list(a.id()).isEmpty(),"user trips deleted");
    System.out.println("TEUM BACKEND SELF TEST: PASS ("+assertions+" assertions)");
  }
}
