package ua.expensetracker.util;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import ua.expensetracker.model.Expense;

/** Groups expenses by calendar month using a HashMap, as introduced in stage 2.1. */
public final class ExpenseGrouping {
    private ExpenseGrouping() { }

    public static Map<YearMonth, List<Expense>> groupByMonth(List<Expense> expenses) {
        Objects.requireNonNull(expenses, "expenses");
        Map<YearMonth, List<Expense>> result = new HashMap<>();
        for (Expense expense : expenses) {
            YearMonth month = YearMonth.from(expense.date());
            result.computeIfAbsent(month, ignored -> new ArrayList<>()).add(expense);
        }
        return result;
    }
}
