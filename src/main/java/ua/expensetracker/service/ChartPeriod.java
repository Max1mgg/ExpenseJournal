package ua.expensetracker.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/** Визначає календарні періоди для фільтрації та групування витрат. */
public enum ChartPeriod {
    DAY("day"), WEEK("week"), MONTH("month"), YEAR("year");

    private final String parameter;

    /** Створює період із його URL-параметром. */
    ChartPeriod(String parameter) { this.parameter = parameter; }

    /** Повертає URL-параметр періоду. */
    public String parameter() { return parameter; }

    /** Обчислює поточний календарний проміжок для заданої дати. */
    public DateRange range(LocalDate today) {
        return range(today, 0);
    }

    /** Обчислює проміжок для поточного або попереднього періоду зі зсувом. */
    public DateRange range(LocalDate today, int offset) {
        return switch (this) {
            case DAY -> {
                LocalDate day = today.plusDays(offset);
                yield new DateRange(day, day);
            }
            case WEEK -> {
                LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(offset);
                yield new DateRange(monday, monday.plusDays(6));
            }
            case MONTH -> {
                YearMonth month = YearMonth.from(today).plusMonths(offset);
                yield new DateRange(month.atDay(1), month.atEndOfMonth());
            }
            case YEAR -> {
                int year = today.getYear() + offset;
                yield new DateRange(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
            }
        };
    }

    /** Перетворює URL-параметр на період, а невідоме значення замінює місяцем. */
    public static ChartPeriod parse(String value) {
        if (value == null || value.isBlank()) return MONTH;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (ChartPeriod period : values()) if (period.parameter.equals(normalized)) return period;
        return MONTH;
    }
}
