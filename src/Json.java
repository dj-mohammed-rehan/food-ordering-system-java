import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tiny JSON reader/writer written with nothing but the JDK.
 * The C server scanned the request body for a "key":value pair; this parser
 * reads the whole body properly, which handles nested objects and arrays.
 */
public class Json {

    private final String s;
    private int i;

    private Json(String s) {
        this.s = s;
    }

    public static Object parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new LinkedHashMap<String, Object>();
        }
        Json p = new Json(text);
        p.ws();
        Object v = p.value();
        return v == null ? new LinkedHashMap<String, Object>() : v;
    }

    private void ws() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
    }

    private Object value() {
        ws();
        if (i >= s.length()) {
            return null;
        }
        char c = s.charAt(i);
        if (c == '{') return object();
        if (c == '[') return array();
        if (c == '"') return string();
        if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
        if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
        if (s.startsWith("null", i)) { i += 4; return null; }
        return number();
    }

    private Map<String, Object> object() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        i++;
        ws();
        if (i < s.length() && s.charAt(i) == '}') { i++; return m; }
        while (i < s.length()) {
            ws();
            String k = string();
            ws();
            if (i < s.length() && s.charAt(i) == ':') i++;
            Object v = value();
            if (k != null) m.put(k, v);
            ws();
            if (i < s.length() && s.charAt(i) == ',') { i++; continue; }
            if (i < s.length() && s.charAt(i) == '}') { i++; }
            break;
        }
        return m;
    }

    private List<Object> array() {
        List<Object> list = new ArrayList<Object>();
        i++;
        ws();
        if (i < s.length() && s.charAt(i) == ']') { i++; return list; }
        while (i < s.length()) {
            list.add(value());
            ws();
            if (i < s.length() && s.charAt(i) == ',') { i++; continue; }
            if (i < s.length() && s.charAt(i) == ']') { i++; }
            break;
        }
        return list;
    }

    private String string() {
        if (i >= s.length() || s.charAt(i) != '"') return null;
        i++;
        StringBuilder b = new StringBuilder();
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '"') return b.toString();
            if (c == '\\' && i < s.length()) {
                char e = s.charAt(i++);
                if (e == 'n') b.append('\n');
                else if (e == 'r') b.append('\r');
                else if (e == 't') b.append('\t');
                else if (e == 'b') b.append('\b');
                else if (e == 'f') b.append('\f');
                else if (e == 'u' && i + 4 <= s.length()) {
                    b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                    i += 4;
                } else b.append(e);
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }

    private Object number() {
        int start = i;
        while (i < s.length()) {
            char c = s.charAt(i);
            if ((c >= '0' && c <= '9') || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') i++;
            else break;
        }
        if (start == i) { i++; return null; }
        try {
            return Double.valueOf(s.substring(start, i));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /* ---------------- typed getters ---------------- */

    @SuppressWarnings("unchecked")
    public static Map<String, Object> map(Object body) {
        return body instanceof Map ? (Map<String, Object>) body : new LinkedHashMap<String, Object>();
    }

    public static String str(Object body, String key, String def) {
        Object v = map(body).get(key);
        return v instanceof String ? (String) v : def;
    }

    public static int integer(Object body, String key, int def) {
        Object v = map(body).get(key);
        if (v instanceof Number) return (int) Math.round(((Number) v).doubleValue());
        if (v instanceof String) {
            try { return Integer.parseInt(((String) v).trim()); } catch (NumberFormatException e) { return def; }
        }
        return def;
    }

    public static double dbl(Object body, String key, double def) {
        Object v = map(body).get(key);
        if (v instanceof Number) return ((Number) v).doubleValue();
        if (v instanceof String) {
            try { return Double.parseDouble(((String) v).trim()); } catch (NumberFormatException e) { return def; }
        }
        return def;
    }

    public static boolean bool(Object body, String key, boolean def) {
        Object v = map(body).get(key);
        if (v instanceof Boolean) return ((Boolean) v).booleanValue();
        if (v instanceof Number) return ((Number) v).doubleValue() != 0;
        if (v instanceof String) {
            String t = ((String) v).trim();
            if (t.equalsIgnoreCase("true") || t.equals("1")) return true;
            if (t.equalsIgnoreCase("false") || t.equals("0")) return false;
        }
        return def;
    }

    /* ---------------- writing ---------------- */

    /** Escapes a string the same way the C server did (control characters are dropped). */
    public static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            if (c == '"') b.append("\\\"");
            else if (c == '\\') b.append("\\\\");
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (c == '\t') b.append("\\t");
            else if (c >= 32) b.append(c);
        }
        return b.toString();
    }

    /** Two decimal places, always with a dot (printf %.2f). */
    public static String money(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
