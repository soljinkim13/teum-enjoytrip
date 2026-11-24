package jakarta.servlet.http;
import java.io.*;
import jakarta.servlet.ServletException;
public abstract class HttpServlet {
  protected void doGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException{}
  protected void doPost(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException{}
  protected void doDelete(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException{}
  protected void service(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException{
    switch(req.getMethod()){case "GET" -> doGet(req,res);case "POST" -> doPost(req,res);case "DELETE" -> doDelete(req,res);default -> {}}
  }
  protected void log(String message,Throwable t){System.err.println(message+": "+t);}
}
