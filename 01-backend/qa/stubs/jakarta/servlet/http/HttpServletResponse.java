package jakarta.servlet.http;
import java.io.*;
public interface HttpServletResponse extends jakarta.servlet.ServletResponse {
  void sendError(int code) throws IOException;
  void setStatus(int code); void setCharacterEncoding(String s); void setContentType(String s);
  void setHeader(String key,String value); PrintWriter getWriter() throws IOException;
}
