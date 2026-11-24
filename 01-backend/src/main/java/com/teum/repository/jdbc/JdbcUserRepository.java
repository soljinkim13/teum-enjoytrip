package com.teum.repository.jdbc;
import com.teum.repository.UserRepository;
import com.teum.model.User;
import java.sql.*;
import java.util.*;
public final class JdbcUserRepository implements UserRepository {
  private final JdbcConnection db;
  public JdbcUserRepository(JdbcConnection db){this.db=db;}
  private static User row(ResultSet rs)throws SQLException{return new User(rs.getString("id"),rs.getString("email"),rs.getString("password_hash"),rs.getString("nickname"),rs.getString("status"),rs.getString("created_at"),rs.getString("updated_at"));}
  private Optional<User> query(String sql,String param){try(Connection c=db.open();PreparedStatement p=c.prepareStatement(sql)){p.setString(1,param);try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(row(r)):Optional.empty();}}catch(SQLException e){throw JdbcConnection.failure(e);}}
  public Optional<User> byId(String id){return query("SELECT * FROM users WHERE id=?",id);}
  public Optional<User> byEmail(String email){return query("SELECT * FROM users WHERE email=?",email);}
  public void insert(User u){try(Connection c=db.open();PreparedStatement p=c.prepareStatement("INSERT INTO users(id,email,password_hash,nickname,status,created_at,updated_at) VALUES(?,?,?,?,?,?,?)")){
    p.setString(1,u.id());p.setString(2,u.email());p.setString(3,u.passwordHash());p.setString(4,u.nickname());p.setString(5,u.status());p.setString(6,u.createdAt());p.setString(7,u.updatedAt());p.executeUpdate();
  }catch(SQLIntegrityConstraintViolationException e){throw new IllegalStateException("duplicate_email",e);}catch(SQLException e){throw JdbcConnection.failure(e);}}
  public void update(User u){try(Connection c=db.open();PreparedStatement p=c.prepareStatement("UPDATE users SET email=?,password_hash=?,nickname=?,status=?,updated_at=? WHERE id=?")){
    p.setString(1,u.email());p.setString(2,u.passwordHash());p.setString(3,u.nickname());p.setString(4,u.status());p.setString(5,u.updatedAt());p.setString(6,u.id());p.executeUpdate();
  }catch(SQLIntegrityConstraintViolationException e){throw new IllegalStateException("duplicate_email",e);}catch(SQLException e){throw JdbcConnection.failure(e);}}
  public void delete(String id){try(Connection c=db.open();PreparedStatement p=c.prepareStatement("DELETE FROM users WHERE id=?")){p.setString(1,id);p.executeUpdate();}catch(SQLException e){throw JdbcConnection.failure(e);}}
}
