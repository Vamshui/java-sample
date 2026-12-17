package com.college.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Minimal JSON support: writes students, reads flat objects with string/number values. */
final class Json {
    private Json() {
    }

    static String write(Student s) {
        return "{\"id\":" + s.id()
                + ",\"name\":" + quote(s.name())
                + ",\"rollNo\":" + quote(s.rollNo())
                + ",\"department\":" + quote(s.department())
                + ",\"year\":" + s.year()
                + ",\"email\":" + quote(s.email())
                + ",\"phone\":" + quote(s.phone())
                + ",\"cgpa\":" + s.cgpa()
                + ",\"status\":" + quote(s.status()) + "}";
    }

    static String write(List<Student> students) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < students.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(write(students.get(i)));
        }
        return sb.append(']').toString();
    }

    static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : (s == null ? "" : s).toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    static Map<String, String> parseObject(String json) {
        Map<String, String> map = new HashMap<>();
        int[] pos = {0};
        skipWs(json, pos);
        expect(json, pos, '{');
        skipWs(json, pos);
        if (peek(json, pos) == '}') {
            return map;
        }
        while (true) {
            skipWs(json, pos);
            String key = readString(json, pos);
            skipWs(json, pos);
            expect(json, pos, ':');
            skipWs(json, pos);
            String value;
            if (peek(json, pos) == '"') {
                value = readString(json, pos);
            } else {
                int start = pos[0];
                while (pos[0] < json.length() && ",}".indexOf(json.charAt(pos[0])) < 0) {
                    pos[0]++;
                }
                value = json.substring(start, pos[0]).trim();
            }
            map.put(key, value);
            skipWs(json, pos);
            char c = peek(json, pos);
            pos[0]++;
            if (c == '}') {
                return map;
            }
            if (c != ',') {
                throw new IllegalArgumentException("Invalid JSON");
            }
        }
    }

    private static char peek(String s, int[] pos) {
        if (pos[0] >= s.length()) {
            throw new IllegalArgumentException("Invalid JSON");
        }
        return s.charAt(pos[0]);
    }

    private static void expect(String s, int[] pos, char c) {
        if (peek(s, pos) != c) {
            throw new IllegalArgumentException("Invalid JSON");
        }
        pos[0]++;
    }

    private static void skipWs(String s, int[] pos) {
        while (pos[0] < s.length() && Character.isWhitespace(s.charAt(pos[0]))) {
            pos[0]++;
        }
    }

    private static String readString(String s, int[] pos) {
        expect(s, pos, '"');
        StringBuilder sb = new StringBuilder();
        while (true) {
            char c = peek(s, pos);
            pos[0]++;
            if (c == '"') {
                return sb.toString();
            }
            if (c != '\\') {
                sb.append(c);
                continue;
            }
            char e = peek(s, pos);
            pos[0]++;
            switch (e) {
                case 'n' -> sb.append('\n');
                case 'r' -> sb.append('\r');
                case 't' -> sb.append('\t');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'u' -> {
                    if (pos[0] + 4 > s.length()) {
                        throw new IllegalArgumentException("Invalid JSON");
                    }
                    sb.append((char) Integer.parseInt(s.substring(pos[0], pos[0] + 4), 16));
                    pos[0] += 4;
                }
                default -> sb.append(e);
            }
        }
    }
}
