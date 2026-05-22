import burp.api.montoya.utilities.json.JsonUtils;
import java.util.*;

/**
 * Lightweight JSON utility implementation using a recursive descent parser.
 * Supports dotted-path navigation (e.g. "key", "key.subkey").
 * No external JSON library required — pure JDK implementation.
 */
public class StubJsonUtils implements JsonUtils {

    // ========== Public API ==========

    @Override
    public boolean isValidJson(String json) {
        if (json == null) return false;
        try { parse(json); return true; }
        catch (Exception e) { return false; }
    }

    @Override
    public String read(String json, String path) {
        Object val = navigateTo(parse(json), path);
        return val == null ? null : toJson(val);
    }

    @Override
    public String readString(String json, String path) {
        Object val = navigateTo(parse(json), path);
        return val instanceof String ? (String) val : null;
    }

    @Override
    public Boolean readBoolean(String json, String path) {
        Object val = navigateTo(parse(json), path);
        return val instanceof Boolean ? (Boolean) val : null;
    }

    @Override
    public Double readDouble(String json, String path) {
        Object val = navigateTo(parse(json), path);
        if (val instanceof Number) return ((Number) val).doubleValue();
        return null;
    }

    @Override
    public Long readLong(String json, String path) {
        Object val = navigateTo(parse(json), path);
        if (val instanceof Number) return ((Number) val).longValue();
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String add(String json, String path, String value) {
        Object root = parse(json);
        Object parsedValue = parseValueParam(value);
        int dot = path.lastIndexOf('.');
        if (dot < 0) {
            if (root instanceof Map) ((Map<String, Object>) root).put(path, parsedValue);
        } else {
            Object parent = navigateTo(root, path.substring(0, dot));
            if (parent instanceof Map) ((Map<String, Object>) parent).put(path.substring(dot + 1), parsedValue);
        }
        return toJson(root);
    }

    @Override
    @SuppressWarnings("unchecked")
    public String update(String json, String path, String value) {
        Object root = parse(json);
        Object parsedValue = parseValueParam(value);
        int dot = path.lastIndexOf('.');
        if (dot < 0) {
            if (root instanceof Map && ((Map<String, Object>) root).containsKey(path))
                ((Map<String, Object>) root).put(path, parsedValue);
        } else {
            Object parent = navigateTo(root, path.substring(0, dot));
            String key = path.substring(dot + 1);
            if (parent instanceof Map && ((Map<String, Object>) parent).containsKey(key))
                ((Map<String, Object>) parent).put(key, parsedValue);
        }
        return toJson(root);
    }

    @Override
    @SuppressWarnings("unchecked")
    public String remove(String json, String path) {
        Object root = parse(json);
        int dot = path.lastIndexOf('.');
        if (dot < 0) {
            if (root instanceof Map) ((Map<String, Object>) root).remove(path);
        } else {
            Object parent = navigateTo(root, path.substring(0, dot));
            if (parent instanceof Map) ((Map<String, Object>) parent).remove(path.substring(dot + 1));
        }
        return toJson(root);
    }

    // ========== Path Navigation ==========

    @SuppressWarnings("unchecked")
    private Object navigateTo(Object root, String path) {
        if (path == null || path.isEmpty()) return root;
        String[] segments = path.split("\\.");
        Object current = root;
        for (String seg : segments) {
            if (current instanceof Map) {
                current = ((Map<String, Object>) current).get(seg);
            } else {
                return null;
            }
        }
        return current;
    }

    /** Try to parse the value as JSON; fall back to string literal. */
    private Object parseValueParam(String value) {
        if (value == null) return null;
        try { return parse(value); }
        catch (Exception e) { return value; }
    }

    // ========== Recursive Descent Parser ==========

    private Object parse(String json) {
        if (json == null) throw new IllegalArgumentException("null input");
        return new JsonParser(json.toCharArray()).parseValue();
    }

    private static class JsonParser {
        private final char[] chars;
        private int pos;

        JsonParser(char[] chars) { this.chars = chars; this.pos = 0; }

        Object parseValue() {
            skipWhitespace();
            if (pos >= chars.length) throw new IllegalArgumentException("Unexpected end of JSON");
            char c = chars[pos];
            if (c == '{') return parseObject();
            if (c == '[') return parseArray();
            if (c == '"') return parseString();
            if (c == 't' || c == 'f') return parseBoolean();
            if (c == 'n') return parseNull();
            if (c == '-' || (c >= '0' && c <= '9')) return parseNumber();
            throw new IllegalArgumentException("Unexpected char '" + c + "' at pos " + pos);
        }

        Map<String, Object> parseObject() {
            expect('{');
            var map = new LinkedHashMap<String, Object>();
            skipWhitespace();
            if (pos < chars.length && chars[pos] == '}') { pos++; return map; }
            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                Object value = parseValue();
                map.put(key, value);
                skipWhitespace();
                if (pos >= chars.length) break;
                if (chars[pos] == ',') { pos++; continue; }
                if (chars[pos] == '}') { pos++; break; }
                throw new IllegalArgumentException("Expected ',' or '}' at pos " + pos);
            }
            return map;
        }

        List<Object> parseArray() {
            expect('[');
            var list = new ArrayList<Object>();
            skipWhitespace();
            if (pos < chars.length && chars[pos] == ']') { pos++; return list; }
            while (true) {
                list.add(parseValue());
                skipWhitespace();
                if (pos >= chars.length) break;
                if (chars[pos] == ',') { pos++; continue; }
                if (chars[pos] == ']') { pos++; break; }
                throw new IllegalArgumentException("Expected ',' or ']' at pos " + pos);
            }
            return list;
        }

        String parseString() {
            expect('"');
            var sb = new StringBuilder();
            while (pos < chars.length) {
                char c = chars[pos++];
                if (c == '"') return sb.toString();
                if (c == '\\' && pos < chars.length) {
                    char esc = chars[pos++];
                    switch (esc) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'u':
                            if (pos + 4 <= chars.length) {
                                String hex = new String(chars, pos, 4);
                                sb.append((char) Integer.parseInt(hex, 16));
                                pos += 4;
                            }
                            break;
                        default: sb.append(esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated string");
        }

        Number parseNumber() {
            int start = pos;
            if (pos < chars.length && chars[pos] == '-') pos++;
            while (pos < chars.length && chars[pos] >= '0' && chars[pos] <= '9') pos++;
            boolean isFloat = false;
            if (pos < chars.length && chars[pos] == '.') { isFloat = true; pos++; while (pos < chars.length && chars[pos] >= '0' && chars[pos] <= '9') pos++; }
            if (pos < chars.length && (chars[pos] == 'e' || chars[pos] == 'E')) { isFloat = true; pos++; if (pos < chars.length && (chars[pos] == '+' || chars[pos] == '-')) pos++; while (pos < chars.length && chars[pos] >= '0' && chars[pos] <= '9') pos++; }
            String numStr = new String(chars, start, pos - start);
            if (isFloat) return Double.parseDouble(numStr);
            long val = Long.parseLong(numStr);
            return val;
        }

        Boolean parseBoolean() {
            if (match("true")) return Boolean.TRUE;
            if (match("false")) return Boolean.FALSE;
            throw new IllegalArgumentException("Expected boolean at pos " + pos);
        }

        Object parseNull() {
            if (match("null")) return null;
            throw new IllegalArgumentException("Expected null at pos " + pos);
        }

        boolean match(String expected) {
            if (pos + expected.length() <= chars.length) {
                for (int i = 0; i < expected.length(); i++) {
                    if (chars[pos + i] != expected.charAt(i)) return false;
                }
                pos += expected.length();
                return true;
            }
            return false;
        }

        void expect(char c) {
            skipWhitespace();
            if (pos >= chars.length || chars[pos] != c)
                throw new IllegalArgumentException("Expected '" + c + "' at pos " + pos);
            pos++;
        }

        void skipWhitespace() {
            while (pos < chars.length && (chars[pos] == ' ' || chars[pos] == '\t' || chars[pos] == '\n' || chars[pos] == '\r')) pos++;
        }
    }

    // ========== JSON Serializer ==========

    @SuppressWarnings("unchecked")
    private String toJson(Object value) {
        if (value == null) return "null";
        if (value instanceof Map) {
            var map = (Map<String, Object>) value;
            var sb = new StringBuilder("{");
            boolean first = true;
            for (var entry : map.entrySet()) {
                if (!first) sb.append(",");
                sb.append("\"").append(escapeString(entry.getKey())).append("\":").append(toJson(entry.getValue()));
                first = false;
            }
            return sb.append("}").toString();
        }
        if (value instanceof List) {
            var list = (List<Object>) value;
            var sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(toJson(list.get(i)));
            }
            return sb.append("]").toString();
        }
        if (value instanceof String) return "\"" + escapeString((String) value) + "\"";
        if (value instanceof Boolean) return value.toString();
        if (value instanceof Long) return value.toString();
        if (value instanceof Number) {
            double d = ((Number) value).doubleValue();
            if (d == Math.floor(d) && !Double.isInfinite(d)) return String.valueOf((long) d);
            return value.toString();
        }
        return "\"" + escapeString(value.toString()) + "\"";
    }

    private String escapeString(String s) {
        var sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }
}
