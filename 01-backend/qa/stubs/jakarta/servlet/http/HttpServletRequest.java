package jakarta.servlet.http;
import java.io.*;
public interface HttpServletRequest extends jakarta.servlet.ServletRequest {
  String getContextPath(); String getServletPath(); String getRequestURI();
  java.util.Map<String,String[]> getParameterMap(); jakarta.servlet.RequestDispatcher getRequestDispatcher(String path);
  String getMethod(); String getPathInfo(); String getContentType(); InputStream getInputStream() throws IOException;
  String getHeader(String key); String getScheme(); String getServerName(); int getServerPort();
  HttpSession getSession(); HttpSession getSession(boolean create); String changeSessionId();
}
