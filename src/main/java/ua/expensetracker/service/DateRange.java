package ua.expensetracker.service;

import java.time.LocalDate;
import java.util.Objects;

/** Зберігає включний календарний проміжок дат. */
public record DateRange(LocalDate from, LocalDate to) {
    /** Перевіряє наявність меж і те, що початок не пізніше завершення. */
    public DateRange {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isAfter(to)) throw new IllegalArgumentException("Range start must not be after its end");
    }

    /** Перевіряє, чи входить дата до проміжку включно з його межами. */
    public boolean contains(LocalDate date) {
        return date != null && !date.isBefore(from) && !date.isAfter(to);
    }
}
