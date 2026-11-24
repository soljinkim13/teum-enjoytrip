package com.teum.repository.jdbc;
import com.teum.repository.ResetTokenRepository;
import java.sql.*;
public final class JdbcResetTokenRepository implements ResetTokenRepository {
  private final JdbcConnection db;
  public JdbcResetTokenRepository(JdbcConnection db){this.db=db;}
  public void put(String hash,String userId,long expires){try(Connection c=db.open();PreparedStatement p=c.prepareStatement("INSERT INTO password_reset_tokens(token_hash,user_id,expires_epoch) VALUES(?,?,?)")){
    p.setString(1,hash);p.setString(2,userId);p.setLong(3,expires);p.executeUpdate();
  }catch(SQLException e){throw JdbcConnection.failure(e);}}
  public String consume(String hash,long now){try(Connection c=db.open()){c.setAutoCommit(false);try{
    String user=null;try(PreparedStatement p=c.prepareStatement("SELECT user_id FROM password_reset_tokens WHERE token_hash=? AND expires_epoch>? FOR UPDATE")){
      p.setString(1,hash);p.setLong(2,now);try(ResultSet r=p.executeQuery()){if(r.next())user=r.getString(1);}}
    if(user!=null){try(PreparedStatement p=c.prepareStatement("DELETE FROM password_reset_tokens WHERE token_hash=?")){p.setString(1,hash);p.executeUpdate();}}
    c.commit();return user;
  }catch(SQLException e){c.rollback();throw e;}}
  catch(SQLException e){throw JdbcConnection.failure(e);}}
}
