package com.teum.repository;
public interface ResetTokenRepository {
  void put(String tokenHash,String userId,long expiresEpoch);
  /** Atomically consumes a valid single-use token and returns the user ID, or null. */
  String consume(String tokenHash,long epochSeconds);
}
