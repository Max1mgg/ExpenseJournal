package ua.expensetracker.filter;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;

/** Фільтрує витрати за необов’язковими початковою та кінцевою датами. */
public final class DateFilterStrategy implements ExpenseFilterStrategy {
    private final LocalDate from;
    private final LocalDate to;
    /** Створює фільтр і перевіряє порядок заданих меж дат. */
    public DateFilterStrategy(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("Start date is after end date");
        this.from = from; this.to = to;
    }
    /** Повертає витрати, дати яких входять до заданого діапазону включно. */
    @Override public List<Expense> filter(List<Expense> expenses) {
        return Objects.requireNonNull(expenses).stream().filter(item -> (from == null || !item.date().isBefore(from))
                && (to == null || !item.date().isAfter(to))).collect(Collectors.toList());
    }
}
