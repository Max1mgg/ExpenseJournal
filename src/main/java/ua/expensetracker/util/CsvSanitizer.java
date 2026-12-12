package ua.expensetracker.util;

import java.util.Objects;

/** Захищає табличні редактори від виконання формул із даних CSV. */
public final class CsvSanitizer {
    /** Забороняє створювати екземпляри класу зі статичними методами. */
    private CsvSanitizer() { }
    /** Додає апостроф перед значенням, яке може бути сприйняте як формула. */
    public static String sanitize(String value) {
        Objects.requireNonNull(value, "value");
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) return "'" + value;
        return value;
    }
}
