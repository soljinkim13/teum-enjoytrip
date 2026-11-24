package com.teum.config;
import com.teum.repository.*;
import com.teum.repository.memory.*;
import com.teum.repository.jdbc.*;
import com.teum.service.*;
public final class Services {
  private static final Services INSTANCE=new Services();
  public final UserService users;public final TripService trips;public final PasswordResetService resets;public final String storageMode;
  public final PreferenceService preferences;public final PlaceService places;
  private Services(){storageMode=System.getenv().getOrDefault("TEUM_STORAGE","memory");UserRepository ur;TripRepository tr;ResetTokenRepository rr;PreferenceRepository pr;JdbcPlaceRepository ar=null;
    if("jdbc".equalsIgnoreCase(storageMode)){
      String url=System.getenv("TEUM_DB_URL"),name=System.getenv("TEUM_DB_USER"),password=System.getenv("TEUM_DB_PASSWORD");
      if(url==null||url.isBlank())throw new IllegalStateException("TEUM_DB_URL is required for jdbc mode");
      JdbcConnection connection=new JdbcConnection(url,name==null?"":name,password==null?"":password);ur=new JdbcUserRepository(connection);tr=new JdbcTripRepository(connection);rr=new JdbcResetTokenRepository(connection);
      pr=new JdbcPreferenceRepository(connection);ar=new JdbcPlaceRepository(connection);
    }else if("memory".equalsIgnoreCase(storageMode)){ur=new MemoryUserRepository();tr=new MemoryTripRepository();rr=new MemoryResetTokenRepository();pr=new MemoryPreferenceRepository();}
    else throw new IllegalStateException("Unknown TEUM_STORAGE: "+storageMode);
    users=new UserService(ur);trips=new TripService(tr);resets=new PasswordResetService(ur,rr,new ResendResetSender());
    preferences=new PreferenceService(pr);places=new PlaceService(ar);
  }
  public static Services get(){return INSTANCE;}
}
