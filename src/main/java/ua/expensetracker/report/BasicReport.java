package ua.expensetracker.report;

import java.util.List;
import java.util.Objects;
import ua.expensetracker.model.Expense;

/** Формує базове текстове зведення для переданого списку витрат. */
public final class BasicReport implements Report {
    private final List<Expense> expenses;
    /** Створює звіт із незмінною копією списку витрат. */
    public BasicReport(List<Expense> expenses) { this.expenses = List.copyOf(Objects.requireNonNull(expenses)); }
    /** Повертає витрати, включені до звіту. */
    @Override public List<Expense> expenses() { return expenses; }
    /** Повертає короткий текстовий підсумок кількості витрат. */
    @Override public String render() { return "Expenses: " + expenses.size(); }
}
