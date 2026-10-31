package com.teum.repository.jdbc;
import java.sql.*;
public final class JdbcConnection {
  private final String url,user,password;
  public JdbcConnection(String url,String user,String password){this.url=url;this.user=user;this.password=password;}
  public Connection open() throws SQLException{return DriverManager.getConnection(url,user,password);}
  public static IllegalStateException failure(SQLException e){return new IllegalStateException("DB query failed",e);}
}
