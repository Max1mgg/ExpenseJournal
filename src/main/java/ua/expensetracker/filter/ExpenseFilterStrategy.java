package ua.expensetracker.filter;

import java.util.List;
import ua.expensetracker.model.Expense;

/** Визначає контракт фільтрації списку витрат. */
@FunctionalInterface
public interface ExpenseFilterStrategy {
    /** Повертає список витрат, що відповідають критерію реалізації. */
    List<Expense> filter(List<Expense> expenses);
}
