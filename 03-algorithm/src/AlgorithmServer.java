import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.nio.charset.StandardCharsets;
import java.net.InetSocketAddress;
import java.util.Map;

public final class AlgorithmServer {
  private static void respond(HttpExchange exchange,int status,Object obj) throws java.io.IOException {
    byte[] bytes=Json.stringify(obj).getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
    exchange.getResponseHeaders().set("Cache-Control","no-store");
    exchange.sendResponseHeaders(status,bytes.length);
    try(var output=exchange.getResponseBody()) { output.write(bytes); }
  }
  public static void main(String[] args) throws Exception {
    int port=Integer.parseInt(System.getenv().getOrDefault("TEUM_JAVA_PORT","8787"));
    var server=HttpServer.create(new InetSocketAddress("127.0.0.1",port),16);
    server.createContext("/health", exchange -> {
      try { if(!"GET".equals(exchange.getRequestMethod())) { respond(exchange,405,Map.of("error","METHOD_NOT_ALLOWED")); return; }
        respond(exchange,200,Map.of("status","ok","engine","java","policyVersion","all-courses-v2"));
      } finally { exchange.close(); }
    });
    server.createContext("/optimize", exchange -> {
      try {
        if(!"POST".equals(exchange.getRequestMethod())) { respond(exchange,405,Map.of("error","METHOD_NOT_ALLOWED")); return; }
        String raw=new String(exchange.getRequestBody().readNBytes(2_000_001),StandardCharsets.UTF_8);
        if(raw.length()>2_000_000) { respond(exchange,413,Map.of("error","TOO_LARGE")); return; }
        Object request=Json.parse(raw);
        var optimized=OptimizationEngine.optimize(OptimizationEngine.fromJson(request));
        respond(exchange,200,OptimizationEngine.response(optimized));
      } catch(IllegalArgumentException err) { respond(exchange,400,Map.of("error","INVALID_REQUEST","message",err.getMessage())); }
        catch(Exception err) { respond(exchange,500,Map.of("error","INTERNAL_ERROR")); }
        finally { exchange.close(); }
    });
    server.start();
    System.out.printf("TEUM Java optimization server listening on 127.0.0.1:%d%n",port);
  }
}
