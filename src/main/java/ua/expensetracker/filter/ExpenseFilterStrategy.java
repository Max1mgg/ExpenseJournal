package ua.expensetracker.filter;

import java.util.List;
import ua.expensetracker.model.Expense;

@FunctionalInterface
public interface ExpenseFilterStrategy {
    List<Expense> filter(List<Expense> expenses);
}
