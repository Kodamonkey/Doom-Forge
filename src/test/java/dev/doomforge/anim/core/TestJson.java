package dev.doomforge.anim.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Minimal JSON reader for tests only: Gson is not on the unit test classpath. No string escapes. */
final class TestJson {
    private final String text;
    private int pos;

    private TestJson(String text) { this.text = text; }

    static Map<String, Object> parse(String json) {
        TestJson reader = new TestJson(json);
        reader.skipSpace();
        Map<String, Object> root = reader.object();
        reader.skipSpace();
        if (reader.pos != json.length()) throw reader.error("trailing text");
        return root;
    }

    private Object value() {
        skipSpace();
        char c = peek();
        if (c == '{') return object();
        if (c == '[') return list();
        if (c == '"') return string();
        int start = pos;
        while (pos < text.length() && ",]} \n\r\t".indexOf(text.charAt(pos)) < 0) pos++;
        String word = text.substring(start, pos);
        return switch (word) {
            case "true" -> true;
            case "false" -> false;
            case "null" -> null;
            default -> Double.valueOf(word);
        };
    }

    private Map<String, Object> object() {
        Map<String, Object> out = new LinkedHashMap<>();
        expect('{');
        if (accept('}')) return out;
        do {
            skipSpace();
            String key = string();
            expect(':');
            out.put(key, value());
        } while (accept(','));
        expect('}');
        return out;
    }

    private List<Object> list() {
        List<Object> out = new ArrayList<>();
        expect('[');
        if (accept(']')) return out;
        do out.add(value()); while (accept(','));
        expect(']');
        return out;
    }

    private String string() {
        expect('"');
        int end = text.indexOf('"', pos);
        if (end < 0) throw error("unclosed string");
        String out = text.substring(pos, end);
        pos = end + 1;
        return out;
    }

    private boolean accept(char c) {
        skipSpace();
        if (peek() != c) return false;
        pos++;
        return true;
    }

    private void expect(char c) {
        if (!accept(c)) throw error("expected '" + c + "'");
    }

    private char peek() {
        if (pos >= text.length()) throw error("unexpected end");
        return text.charAt(pos);
    }

    private void skipSpace() {
        while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) pos++;
    }

    private IllegalArgumentException error(String what) {
        return new IllegalArgumentException(what + " at " + pos);
    }
}
