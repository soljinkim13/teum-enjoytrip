package com.teum.repository.jdbc;
import java.sql.*;
public final class JdbcConnection {
  private final String url,user,password;
  public JdbcConnection(String url,String user,String password){
    this.url=url;this.user=user;this.password=password;
    // Tomcat's common loader may initialize DriverManager before the WAR loader.
    try{Class.forName("com.mysql.cj.jdbc.Driver");}
    catch(ClassNotFoundException e){throw new IllegalStateException("MySQL Connector/J is missing from WEB-INF/lib",e);}
  }
  public Connection open() throws SQLException{return DriverManager.getConnection(url,user,password);}
  public static IllegalStateException failure(SQLException e){return new IllegalStateException("DB query failed",e);}
}
