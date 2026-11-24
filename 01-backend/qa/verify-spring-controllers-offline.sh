#!/usr/bin/env bash
# Compile and exercise actual Spring Controller method bodies against minimal test API stubs.
# This is NOT a substitute for Maven/Spring container startup.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/stubs" "$TMP/classes"
python3 - "$TMP/stubs" <<'PY'
from pathlib import Path
import sys
root=Path(sys.argv[1])
def write(path,src):
    dest=root/path
    dest.parent.mkdir(parents=True,exist_ok=True)
    dest.write_text(src,encoding='utf8')
for category, names, target in [
 ('org/springframework/web/bind/annotation',
  ['RestController','RestControllerAdvice','GetMapping','PostMapping','PatchMapping','DeleteMapping','RequestMapping','PathVariable','ExceptionHandler'],
  ['TYPE','TYPE','METHOD','METHOD','METHOD','METHOD','TYPE,java.lang.annotation.ElementType.METHOD','PARAMETER','METHOD']),
 ('org/springframework/stereotype',['Controller','Service'],['TYPE','TYPE']),
 ('org/springframework/transaction/annotation',['Transactional'],['TYPE,java.lang.annotation.ElementType.METHOD'])]:
    for name,targets in zip(names,target):
        t=targets.split(',')
        arr=','.join('java.lang.annotation.ElementType.'+s if not s.startswith('java.') else s for s in t)
        if name=='ExceptionHandler': values='Class<?>[] value() default {};'
        elif name in ('GetMapping','PostMapping','PatchMapping','DeleteMapping','RequestMapping','PathVariable'): values='String[] value() default {};'
        else: values=''
        write(f'{category}/{name}.java',f'''package {category.replace('/','.')};
@java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({{{arr}}})
public @interface {name} {{ {values} }}
''')
write('org/springframework/http/HttpHeaders.java', '''package org.springframework.http;
public final class HttpHeaders { public static final String CACHE_CONTROL="Cache-Control"; }
''')
write('org/springframework/http/HttpStatusCode.java','''package org.springframework.http;
public class HttpStatusCode {
 private final int n;
 protected HttpStatusCode(int n){this.n=n;}
 public int value(){return n;}
 public static HttpStatusCode valueOf(int n){return new HttpStatusCode(n);}
}
''')
write('org/springframework/http/HttpStatus.java','''package org.springframework.http;
public final class HttpStatus extends HttpStatusCode {
 public static final HttpStatus NOT_FOUND=new HttpStatus(404);
 private HttpStatus(int n){super(n);}
}
''')
write('org/springframework/http/MediaType.java','''package org.springframework.http;
public final class MediaType { public MediaType(String a,String b,java.nio.charset.Charset c){} }
''')
write('org/springframework/http/ResponseEntity.java','''package org.springframework.http;
public final class ResponseEntity<T> {
 private final int code;private final T value;
 public ResponseEntity(int c,T b){code=c;value=b;}
 public HttpStatusCode getStatusCode(){return HttpStatusCode.valueOf(code);}
 public T getBody(){return value;}
 public static Builder status(HttpStatusCode s){return new Builder(s.value());}
 public static class Builder {
  private final int c;public Builder(int c){this.c=c;}
  public Builder header(String k,String v){return this;}
  public Builder contentType(MediaType m){return this;}
  public ResponseEntity<String> body(String value){return new ResponseEntity<>(c,value);}
 }
}
''')
write('org/springframework/web/HttpRequestMethodNotSupportedException.java','''package org.springframework.web;
public class HttpRequestMethodNotSupportedException extends Exception {}
''')
write('org/springframework/web/server/ResponseStatusException.java','''package org.springframework.web.server;
import org.springframework.http.*;
public class ResponseStatusException extends RuntimeException {
 private final HttpStatusCode status;
 public ResponseStatusException(HttpStatusCode status){this.status=status;}
 public HttpStatusCode getStatusCode(){return status;}
}
''')
write('org/springframework/web/servlet/resource/NoResourceFoundException.java','''package org.springframework.web.servlet.resource;
public class NoResourceFoundException extends Exception {}
''')
PY
find "$TMP/stubs" -name '*.java' -print > "$TMP/sources.txt"
find "$ROOT/qa/stubs/jakarta" -name '*.java' -print >> "$TMP/sources.txt"
for section in model repository memory service security util; do
  if [[ "$section" == 'memory' ]]; then
    find "$ROOT/src/main/java/com/teum/repository/memory" -name '*.java' -print >> "$TMP/sources.txt"
  else
    find "$ROOT/src/main/java/com/teum/$section" -maxdepth 1 -name '*.java' -print >> "$TMP/sources.txt"
  fi
done
find "$ROOT/src/main/java/com/teum/spring/controller" -name '*.java' -print >> "$TMP/sources.txt"
find "$ROOT/src/main/java/com/teum/spring/service" -name '*.java' -print >> "$TMP/sources.txt"
printf '%s\n' "$ROOT/qa/src/spring/com/teum/SpringControllerOfflineTest.java" >> "$TMP/sources.txt"
javac --release 21 -encoding UTF-8 -d "$TMP/classes" @"$TMP/sources.txt"
java -cp "$TMP/classes" com.teum.SpringControllerOfflineTest
