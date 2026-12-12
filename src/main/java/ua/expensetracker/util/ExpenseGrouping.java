package ua.expensetracker.util;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;

/** Містить допоміжні операції групування витрат за календарними періодами. */
public final class ExpenseGrouping {
    /** Забороняє створювати екземпляри класу зі статичними методами. */
    private ExpenseGrouping() { }

    /** Групує витрати за роком і місяцем їхньої дати. */
    public static Map<YearMonth, List<Expense>> groupByMonth(List<Expense> expenses) {
        Objects.requireNonNull(expenses, "expenses");
        return expenses.stream().collect(Collectors.groupingBy(expense -> YearMonth.from(expense.date())));
    }
}
