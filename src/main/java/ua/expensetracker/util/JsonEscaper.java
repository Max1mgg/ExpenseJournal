package ua.expensetracker.util;

import java.util.Objects;

/** Містить екранування рядків для безпечного вбудовування в JSON. */
public final class JsonEscaper {
    /** Забороняє створювати екземпляри класу зі статичними методами. */
    private JsonEscaper() { }
    /** Перетворює спеціальні символи рядка на безпечні JSON-послідовності. */
    public static String escape(String value) {
        Objects.requireNonNull(value, "value");
        StringBuilder out = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '<' -> out.append("\\u003C");
                case '>' -> out.append("\\u003E");
                case '&' -> out.append("\\u0026");
                case '\u2028' -> out.append("\\u2028");
                case '\u2029' -> out.append("\\u2029");
                default -> { if (c < 0x20) out.append("\\u%04X".formatted((int) c)); else out.append(c); }
            }
        }
        return out.toString();
    }
}
