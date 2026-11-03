package ua.expensetracker.service;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;

/** Stream-based expense summaries. Different currencies are never added together. */
public final class ExpenseAnalytics {
    public List<CategoryTotal> sumByCategory(List<Expense> expenses) {
        Objects.requireNonNull(expenses, "expenses");
        Map<CategoryCurrency, BigDecimal> totals = expenses.stream()
                .filter(expense -> expense.status() == ExpenseStatus.CONFIRMED)
                .collect(Collectors.groupingBy(
                        expense -> new CategoryCurrency(expense.category().id(), expense.category().name(),
                                expense.money().currency()),
                        Collectors.reducing(BigDecimal.ZERO, expense -> expense.money().amount(), BigDecimal::add)));
        return totals.entrySet().stream()
                .map(entry -> new CategoryTotal(entry.getKey().categoryId(), entry.getKey().categoryName(),
                        entry.getKey().currency(), entry.getValue()))
                .toList();
    }

    private record CategoryCurrency(Long categoryId, String categoryName, Currency currency) { }

    public record CategoryTotal(Long categoryId, String categoryName, Currency currency, BigDecimal amount) { }
}
