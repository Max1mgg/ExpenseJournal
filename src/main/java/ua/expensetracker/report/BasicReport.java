package ua.expensetracker.report;

import java.util.List;
import java.util.Objects;
import ua.expensetracker.model.Expense;

public final class BasicReport implements Report {
    private final List<Expense> expenses;
    public BasicReport(List<Expense> expenses) { this.expenses = List.copyOf(Objects.requireNonNull(expenses)); }
    @Override public List<Expense> expenses() { return expenses; }
    @Override public String render() { return "Expenses: " + expenses.size(); }
}
