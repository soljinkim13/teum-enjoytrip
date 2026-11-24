package com.teum.service;
public class ServiceError extends RuntimeException {
  public final int status;public final String code;
  public ServiceError(int status,String code,String message){super(message);this.status=status;this.code=code;}
}
