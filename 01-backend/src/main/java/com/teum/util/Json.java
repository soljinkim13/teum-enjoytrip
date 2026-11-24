package com.teum.util;
import java.util.*;

/** Small bounded JSON codec used to keep this classroom JDK 21 service dependency-free. */
public final class Json {
  private final String text;
  private int pos = 0;
  private Json(String text) { this.text = text; }
  public static Object parse(String value) {
    if (value == null || value.length() > 2_000_000) throw new IllegalArgumentException("Invalid JSON length");
    var parser = new Json(value);
    Object out = parser.value(0);
    parser.ws();
    if (parser.pos != parser.text.length()) throw new IllegalArgumentException("Trailing data");
    return out;
  }
  public static String stringify(Object value) {
    StringBuilder sb = new StringBuilder();
    emit(sb, value); return sb.toString();
  }
  private void ws() { while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) pos++; }
  private boolean eat(char c) { ws(); if (pos < text.length() && text.charAt(pos)==c) { pos++; return true; } return false; }
  private void expect(char c) { if (!eat(c)) throw new IllegalArgumentException("Expected '"+c+"' at "+pos); }
  private Object value(int depth) {
    if (depth > 48) throw new IllegalArgumentException("JSON too deep");
    ws(); if (pos >= text.length()) throw new IllegalArgumentException("Unexpected end of JSON");
    char c = text.charAt(pos);
    if (c=='"') return string();
    if (c=='{') {
      pos++; Map<String,Object> obj = new LinkedHashMap<>(); ws();
      if (eat('}')) return obj;
      do { ws(); if (pos>=text.length() || text.charAt(pos)!='"') throw new IllegalArgumentException("Invalid object key");
        String key=string(); expect(':'); obj.put(key,value(depth+1)); if (eat('}')) return obj;
        expect(',');
      } while (true);
    }
    if (c=='[') {
      pos++; List<Object> arr = new ArrayList<>();
      if (eat(']')) return arr;
      do { arr.add(value(depth+1)); if (eat(']')) return arr; expect(','); } while (true);
    }
    if (text.startsWith("true",pos)) { pos+=4; return Boolean.TRUE; }
    if (text.startsWith("false",pos)) { pos+=5; return Boolean.FALSE; }
    if (text.startsWith("null",pos)) { pos+=4; return null; }
    int start=pos;
    if (c=='-') pos++;
    while(pos<text.length() && Character.isDigit(text.charAt(pos))) pos++;
    if(pos<text.length() && text.charAt(pos)=='.') { pos++; while(pos<text.length() && Character.isDigit(text.charAt(pos))) pos++; }
    if(pos<text.length() && (text.charAt(pos)=='e'||text.charAt(pos)=='E')) {
      pos++; if(pos<text.length() && (text.charAt(pos)=='+'||text.charAt(pos)=='-')) pos++;
      while(pos<text.length() && Character.isDigit(text.charAt(pos))) pos++;
    }
    if (start==pos) throw new IllegalArgumentException("Unexpected token at "+pos);
    try { double num=Double.parseDouble(text.substring(start,pos));
      if(!Double.isFinite(num)) throw new IllegalArgumentException("Non-finite number"); return num;
    } catch(NumberFormatException e) { throw new IllegalArgumentException("Bad number",e); }
  }
  private String string() {
    expect('"'); StringBuilder sb=new StringBuilder();
    while(pos<text.length()) {
      char c=text.charAt(pos++); if(c=='"') return sb.toString();
      if(c=='\\') {
        if(pos>=text.length()) throw new IllegalArgumentException("Bad escape");
        char e=text.charAt(pos++);
        switch(e) {
          case '"' -> sb.append('"'); case '\\' -> sb.append('\\'); case '/' -> sb.append('/');
          case 'b' -> sb.append('\b'); case 'f' -> sb.append('\f'); case 'n' -> sb.append('\n');
          case 'r' -> sb.append('\r'); case 't' -> sb.append('\t');
          case 'u' -> { if(pos+4>text.length()) throw new IllegalArgumentException("Invalid unicode");
            sb.append((char)Integer.parseInt(text.substring(pos,pos+4),16)); pos+=4; }
          default -> throw new IllegalArgumentException("Invalid escape");
        }
      } else { if(c<32) throw new IllegalArgumentException("Control character"); sb.append(c); }
    }
    throw new IllegalArgumentException("Unterminated string");
  }
  private static void emit(StringBuilder sb, Object v) {
    if(v==null) { sb.append("null"); return; }
    if(v instanceof String str) {
      sb.append('"'); for(int i=0;i<str.length();i++) { char c=str.charAt(i);
        switch(c) { case '"' -> sb.append("\\\""); case '\\' -> sb.append("\\\\"); case '\n' -> sb.append("\\n");
          case '\r' -> sb.append("\\r"); case '\t' -> sb.append("\\t");
          default -> { if(c<32) sb.append(String.format("\\u%04x",(int)c)); else sb.append(c); }
        }
      } sb.append('"'); return;
    }
    if(v instanceof Number n) { double d=n.doubleValue(); if(!Double.isFinite(d)) throw new IllegalArgumentException("NaN/Infinity"); sb.append(v); return; }
    if(v instanceof Boolean) { sb.append(v); return; }
    if(v instanceof Map<?,?> m) { sb.append('{'); boolean first=true;
      for(var e:m.entrySet()) { if(!first) sb.append(','); first=false; emit(sb,String.valueOf(e.getKey())); sb.append(':'); emit(sb,e.getValue()); }
      sb.append('}'); return;
    }
    if(v instanceof Iterable<?> collection) { sb.append('['); boolean first=true;
      for(Object obj:collection) { if(!first) sb.append(','); first=false; emit(sb,obj); } sb.append(']'); return;
    }
    throw new IllegalArgumentException("Cannot serialize: "+v.getClass());
  }
}
