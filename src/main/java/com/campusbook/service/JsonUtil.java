package com.campusbook.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Helper JSON ringan tanpa library eksternal (murni Java 17) untuk parsing dan
 * serialisasi komunikasi HTTP/JSON antara aplikasi Java dan PHP REST API.
 */
public final class JsonUtil {

    private JsonUtil() {
        // Utility class
    }

    /**
     * Mem-parse teks JSON menjadi struktur Java:
     * JSON object -> {@code Map<String, Object>},
     * JSON array -> {@code List<Object>},
     * string -> {@code String}, number -> {@code Long}/{@code Double},
     * boolean -> {@code Boolean}, null -> {@code null}.
     *
     * @param json string JSON mentah
     * @return objek hasil parsing
     * @throws IllegalArgumentException jika string kosong atau format JSON tidak valid
     */
    public static Object parse(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Data JSON tidak boleh kosong.");
        }
        Parser parser = new Parser(json);
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.isAtEnd()) {
            throw new IllegalArgumentException(
                    "Format JSON tidak valid: terdapat karakter tak terduga di posisi " + parser.pos + ".");
        }
        return value;
    }

    /**
     * Mem-parse teks JSON dan memastikan elemen akarnya berupa JSON object.
     *
     * @param json string JSON object
     * @return map key-value hasil parsing
     * @throws IllegalArgumentException jika bukan JSON object yang valid
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        Object parsed = parse(json);
        if (!(parsed instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("Format JSON tidak valid: diharapkan JSON object.");
        }
        return (Map<String, Object>) parsed;
    }

    /**
     * Mem-parse teks JSON dan memastikan elemen akarnya berupa JSON array.
     *
     * @param json string JSON array
     * @return list elemen hasil parsing
     * @throws IllegalArgumentException jika bukan JSON array yang valid
     */
    @SuppressWarnings("unchecked")
    public static List<Object> parseArray(String json) {
        Object parsed = parse(json);
        if (!(parsed instanceof List<?>)) {
            throw new IllegalArgumentException("Format JSON tidak valid: diharapkan JSON array.");
        }
        return (List<Object>) parsed;
    }

    /**
     * Mengambil nilai String dari map JSON secara aman.
     *
     * @param map          map hasil parsing
     * @param key          nama field
     * @param defaultValue nilai default bila field tidak ada atau null
     * @return nilai String
     */
    public static String getString(Map<String, Object> map, String key, String defaultValue) {
        if (map == null || key == null || !map.containsKey(key)) {
            return defaultValue;
        }
        Object value = map.get(key);
        if (value == null) {
            return defaultValue;
        }
        return String.valueOf(value);
    }

    /**
     * Mengambil nilai integer dari map JSON secara aman (mendukung Number maupun String numerik).
     *
     * @param map          map hasil parsing
     * @param key          nama field
     * @param defaultValue nilai default bila tidak ada atau gagal dikonversi
     * @return nilai int
     */
    public static int getInt(Map<String, Object> map, String key, int defaultValue) {
        if (map == null || key == null || !map.containsKey(key)) {
            return defaultValue;
        }
        Object value = map.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            try {
                return Integer.parseInt(str.trim());
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    /**
     * Mengambil nilai boolean dari map JSON secara aman (mendukung Boolean, 0/1, atau String).
     *
     * @param map          map hasil parsing
     * @param key          nama field
     * @param defaultValue nilai default bila tidak ada atau null
     * @return nilai boolean
     */
    public static boolean getBoolean(Map<String, Object> map, String key, boolean defaultValue) {
        if (map == null || key == null || !map.containsKey(key)) {
            return defaultValue;
        }
        Object value = map.get(key);
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        if (value instanceof String str) {
            String normalized = str.trim().toLowerCase();
            if ("true".equals(normalized) || "1".equals(normalized)) {
                return true;
            }
            if ("false".equals(normalized) || "0".equals(normalized)) {
                return false;
            }
        }
        return defaultValue;
    }

    /**
     * Mengambil nested JSON object dari map.
     *
     * @param map map induk
     * @param key nama field
     * @return nested map, atau {@code null} jika tidak ada / bukan object
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> getObject(Map<String, Object> map, String key) {
        if (map == null || key == null) {
            return null;
        }
        Object value = map.get(key);
        if (value instanceof Map<?, ?>) {
            return (Map<String, Object>) value;
        }
        return null;
    }

    /**
     * Mengambil nested JSON array dari map.
     *
     * @param map map induk
     * @param key nama field
     * @return list elemen, atau list kosong jika tidak ada / bukan array
     */
    @SuppressWarnings("unchecked")
    public static List<Object> getList(Map<String, Object> map, String key) {
        if (map == null || key == null) {
            return Collections.emptyList();
        }
        Object value = map.get(key);
        if (value instanceof List<?>) {
            return (List<Object>) value;
        }
        return Collections.emptyList();
    }

    /**
     * Menserialisasi objek Java sederhana (Map, Collection, String, Number, Boolean, null)
     * menjadi string JSON valid.
     *
     * @param value objek yang akan diserialisasi
     * @return representasi JSON string
     */
    public static String toJson(Object value) {
        StringBuilder sb = new StringBuilder();
        writeJson(value, sb);
        return sb.toString();
    }

    /**
     * Meng-escape karakter khusus agar aman dimasukkan ke dalam literal string JSON.
     *
     * @param value string mentah
     * @return string yang sudah di-escape (tanpa tanda kutip pembuka/penutup)
     */
    public static String escapeString(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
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
        return sb.toString();
    }

    private static void writeJson(Object value, StringBuilder sb) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String str) {
            sb.append('"').append(escapeString(str)).append('"');
        } else if (value instanceof Number || value instanceof Boolean) {
            sb.append(value);
        } else if (value instanceof Map<?, ?> map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append('"').append(escapeString(String.valueOf(entry.getKey()))).append("\":");
                writeJson(entry.getValue(), sb);
            }
            sb.append('}');
        } else if (value instanceof Collection<?> collection) {
            sb.append('[');
            boolean first = true;
            for (Object item : collection) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                writeJson(item, sb);
            }
            sb.append(']');
        } else {
            sb.append('"').append(escapeString(String.valueOf(value))).append('"');
        }
    }

    /**
     * Recursive-descent JSON parser internal sesuai RFC 8259.
     */
    private static final class Parser {
        private final String input;
        private final int length;
        private int pos;

        Parser(String input) {
            this.input = input;
            this.length = input.length();
            this.pos = 0;
        }

        boolean isAtEnd() {
            return pos >= length;
        }

        void skipWhitespace() {
            while (pos < length) {
                char c = input.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                    pos++;
                } else {
                    break;
                }
            }
        }

        Object parseValue() {
            skipWhitespace();
            if (isAtEnd()) {
                throw new IllegalArgumentException("Format JSON tidak lengkap pada akhir teks.");
            }
            char c = input.charAt(pos);
            return switch (c) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't' -> parseLiteral("true", Boolean.TRUE);
                case 'f' -> parseLiteral("false", Boolean.FALSE);
                case 'n' -> parseLiteral("null", null);
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        yield parseNumber();
                    }
                    throw new IllegalArgumentException(
                            "Karakter JSON tidak valid '" + c + "' di posisi " + pos + ".");
                }
            };
        }

        private Map<String, Object> parseObject() {
            expect('{');
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (peek('}')) {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (!peek('"')) {
                    throw new IllegalArgumentException(
                            "Kunci JSON object harus berupa string di posisi " + pos + ".");
                }
                String key = parseString();
                skipWhitespace();
                expect(':');
                Object value = parseValue();
                map.put(key, value);
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek('}')) {
                    pos++;
                    break;
                } else {
                    throw new IllegalArgumentException(
                            "Diharapkan ',' atau '}' dalam JSON object di posisi " + pos + ".");
                }
            }
            return map;
        }

        private List<Object> parseArray() {
            expect('[');
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (peek(']')) {
                pos++;
                return list;
            }
            while (true) {
                Object value = parseValue();
                list.add(value);
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek(']')) {
                    pos++;
                    break;
                } else {
                    throw new IllegalArgumentException(
                            "Diharapkan ',' atau ']' dalam JSON array di posisi " + pos + ".");
                }
            }
            return list;
        }

        private String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < length) {
                char c = input.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (pos >= length) {
                        throw new IllegalArgumentException("Urutan escape JSON tidak lengkap.");
                    }
                    char escaped = input.charAt(pos++);
                    switch (escaped) {
                        case '"' -> sb.append('"');
                        case '\\' -> sb.append('\\');
                        case '/' -> sb.append('/');
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > length) {
                                throw new IllegalArgumentException("Urutan escape Unicode JSON tidak lengkap.");
                            }
                            String hex = input.substring(pos, pos + 4);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                            } catch (NumberFormatException e) {
                                throw new IllegalArgumentException("Kode Unicode JSON tidak valid: \\u" + hex);
                            }
                            pos += 4;
                        }
                        default -> throw new IllegalArgumentException(
                                "Karakter escape JSON tidak dikenal: \\" + escaped);
                    }
                } else if (c < 0x20) {
                    throw new IllegalArgumentException(
                            "Karakter kontrol tidak diizinkan dalam string JSON di posisi " + (pos - 1) + ".");
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("String JSON tidak ditutup dengan tanda kutip.");
        }

        private Number parseNumber() {
            int start = pos;
            if (peek('-')) {
                pos++;
            }
            if (isAtEnd()) {
                throw new IllegalArgumentException("Format angka JSON tidak valid di posisi " + start + ".");
            }
            if (peek('0')) {
                pos++;
            } else if (input.charAt(pos) >= '1' && input.charAt(pos) <= '9') {
                while (pos < length && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            } else {
                throw new IllegalArgumentException("Format angka JSON tidak valid di posisi " + pos + ".");
            }

            boolean isFloating = false;
            if (peek('.')) {
                isFloating = true;
                pos++;
                if (isAtEnd() || !Character.isDigit(input.charAt(pos))) {
                    throw new IllegalArgumentException("Bagian desimal angka JSON tidak valid di posisi " + pos + ".");
                }
                while (pos < length && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }
            if (peek('e') || peek('E')) {
                isFloating = true;
                pos++;
                if (peek('+') || peek('-')) {
                    pos++;
                }
                if (isAtEnd() || !Character.isDigit(input.charAt(pos))) {
                    throw new IllegalArgumentException("Eksponen angka JSON tidak valid di posisi " + pos + ".");
                }
                while (pos < length && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }

            String token = input.substring(start, pos);
            try {
                if (isFloating) {
                    return Double.parseDouble(token);
                }
                return Long.parseLong(token);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Nilai angka JSON di luar jangkauan: " + token, e);
            }
        }

        private Object parseLiteral(String expected, Object value) {
            if (input.startsWith(expected, pos)) {
                pos += expected.length();
                return value;
            }
            throw new IllegalArgumentException(
                    "Literal JSON tidak valid di posisi " + pos + " (diharapkan '" + expected + "').");
        }

        private boolean peek(char expected) {
            return pos < length && input.charAt(pos) == expected;
        }

        private void expect(char expected) {
            if (pos >= length || input.charAt(pos) != expected) {
                throw new IllegalArgumentException(
                        "Diharapkan karakter '" + expected + "' di posisi " + pos + ".");
            }
            pos++;
        }
    }
}
