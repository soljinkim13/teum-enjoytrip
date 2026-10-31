package jakarta.servlet.http;
public interface HttpSession { Object getAttribute(String key); void setAttribute(String key,Object value); void removeAttribute(String key); void invalidate(); }
