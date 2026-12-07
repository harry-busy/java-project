package edu.campus;

import java.util.*;

/** Small strict JSON codec, keeping the classroom build dependency free. */
public final class Json {
  private Json() {}

  public static Object parse(String source) {
    Parser p = new Parser(source);
    Object result = p.value();
    p.space();
    if (p.i != source.length()) throw new IllegalArgumentException("Unexpected JSON content");
    return result;
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> object(String source) {
    Object v = parse(source);
    if (!(v instanceof Map)) throw new IllegalArgumentException("A JSON object is required");
    return (Map<String, Object>) v;
  }

  public static String stringify(Object value) {
    if (value == null) return "null";
    if (value instanceof String s) {
      StringBuilder b = new StringBuilder("\"");
      for (char c : s.toCharArray())
        switch (c) {
          case '"' -> b.append("\\\"");
          case '\\' -> b.append("\\\\");
          case '\n' -> b.append("\\n");
          case '\r' -> b.append("\\r");
          case '\t' -> b.append("\\t");
          default -> {
            if (c < 32) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
          }
        }
      return b.append('"').toString();
    }
    if (value instanceof Number || value instanceof Boolean) return value.toString();
    if (value instanceof Map<?, ?> m) {
      StringJoiner j = new StringJoiner(",", "{", "}");
      m.forEach((k, v) -> j.add(stringify(k.toString()) + ":" + stringify(v)));
      return j.toString();
    }
    if (value instanceof Iterable<?> a) {
      StringJoiner j = new StringJoiner(",", "[", "]");
      a.forEach(v -> j.add(stringify(v)));
      return j.toString();
    }
    throw new IllegalArgumentException("Unsupported JSON type: " + value.getClass());
  }

  private static final class Parser {
    final String s;
    int i;
    int depth;

    Parser(String s) {
      this.s = Objects.requireNonNull(s);
    }

    void space() {
      while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    char take() {
      if (i >= s.length()) throw new IllegalArgumentException("Incomplete JSON");
      return s.charAt(i++);
    }

    Object value() {
      space();
      if (++depth > 64) throw new IllegalArgumentException("JSON nesting is too deep");
      try {
        if (i >= s.length()) throw new IllegalArgumentException("Missing JSON value");
        char c = s.charAt(i);
        if (c == '"') return string();
        if (c == '{') return object();
        if (c == '[') return array();
        if (s.startsWith("true", i)) {
          i += 4;
          return true;
        }
        if (s.startsWith("false", i)) {
          i += 5;
          return false;
        }
        if (s.startsWith("null", i)) {
          i += 4;
          return null;
        }
        int start = i;
        if (c == '-') i++;
        if (i < s.length() && s.charAt(i) == '0') i++;
        else {
          int digits = i;
          while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
          if (i == digits) throw new IllegalArgumentException("Invalid JSON number");
        }
        if (i < s.length() && s.charAt(i) == '.') {
          i++;
          int digits = i;
          while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
          if (i == digits) throw new IllegalArgumentException("Invalid decimal");
        }
        if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
          i++;
          if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
          int digits = i;
          while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
          if (i == digits) throw new IllegalArgumentException("Invalid exponent");
        }
        String n = s.substring(start, i);
        try {
          return new java.math.BigDecimal(n);
        } catch (NumberFormatException e) {
          throw new IllegalArgumentException("Invalid JSON value");
        }
      } finally {
        depth--;
      }
    }

    String string() {
      if (take() != '"') throw new IllegalArgumentException("Expected string");
      StringBuilder b = new StringBuilder();
      while (true) {
        char c = take();
        if (c == '"') return b.toString();
        if (c < 32) throw new IllegalArgumentException("Unescaped control character");
        if (c == '\\') {
          char e = take();
          switch (e) {
            case '"', '\\', '/' -> b.append(e);
            case 'b' -> b.append('\b');
            case 'f' -> b.append('\f');
            case 'n' -> b.append('\n');
            case 'r' -> b.append('\r');
            case 't' -> b.append('\t');
            case 'u' -> {
              if (i + 4 > s.length()) throw new IllegalArgumentException("Invalid unicode escape");
              try {
                b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
              } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid unicode escape");
              }
              i += 4;
            }
            default -> throw new IllegalArgumentException("Invalid JSON escape");
          }
        } else b.append(c);
      }
    }

    Map<String, Object> object() {
      take();
      Map<String, Object> m = new LinkedHashMap<>();
      space();
      if (i < s.length() && s.charAt(i) == '}') {
        i++;
        return m;
      }
      while (true) {
        space();
        String k = string();
        space();
        if (take() != ':') throw new IllegalArgumentException("Expected colon");
        if (m.containsKey(k)) throw new IllegalArgumentException("Duplicate JSON key");
        m.put(k, value());
        space();
        char c = take();
        if (c == '}') return m;
        if (c != ',') throw new IllegalArgumentException("Expected comma");
      }
    }

    List<Object> array() {
      take();
      List<Object> a = new ArrayList<>();
      space();
      if (i < s.length() && s.charAt(i) == ']') {
        i++;
        return a;
      }
      while (true) {
        a.add(value());
        space();
        char c = take();
        if (c == ']') return a;
        if (c != ',') throw new IllegalArgumentException("Expected comma");
      }
    }
  }
}
