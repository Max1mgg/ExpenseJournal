package ua.expensetracker.util;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;

/** Groups expenses by calendar month using a HashMap, as introduced in stage 2.1. */
public final class ExpenseGrouping {
    private ExpenseGrouping() { }

    public static Map<YearMonth, List<Expense>> groupByMonth(List<Expense> expenses) {
        Objects.requireNonNull(expenses, "expenses");
        return expenses.stream().collect(Collectors.groupingBy(expense -> YearMonth.from(expense.date())));
    }
}
