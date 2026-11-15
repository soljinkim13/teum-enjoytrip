package jakarta.servlet;
import java.io.IOException;
public interface RequestDispatcher { void forward(ServletRequest req,ServletResponse res)throws IOException,ServletException; }
