package com.teum.security;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.*;
import java.util.*;
public final class Passwords {
  private static final int ITERATIONS=310000;
  private static final SecureRandom RANDOM=new SecureRandom();
  private Passwords(){}
  private static byte[] derive(char[] value,byte[] salt,int iterations){
    PBEKeySpec spec=new PBEKeySpec(value,salt,iterations,256);
    try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
    catch(Exception e){throw new IllegalStateException("password hashing unavailable",e);}
    finally{spec.clearPassword();}
  }
  public static String hash(String password){byte[] salt=new byte[16];RANDOM.nextBytes(salt);
    return "pbkdf2-sha256$"+ITERATIONS+"$"+Base64.getEncoder().encodeToString(salt)+"$"+Base64.getEncoder().encodeToString(derive(password.toCharArray(),salt,ITERATIONS));}
  public static boolean verify(String password,String stored){
    try{String[] parts=stored.split("\\$");if(parts.length!=4||!parts[0].equals("pbkdf2-sha256"))return false;
      int iterations=Integer.parseInt(parts[1]);if(iterations<100000||iterations>1000000)return false;
      return MessageDigest.isEqual(Base64.getDecoder().decode(parts[3]),derive(password.toCharArray(),Base64.getDecoder().decode(parts[2]),iterations));
    }catch(RuntimeException e){return false;}
  }
}
