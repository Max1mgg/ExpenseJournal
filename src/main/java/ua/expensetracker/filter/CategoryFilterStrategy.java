package ua.expensetracker.filter;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;

/** Фільтрує витрати за ідентифікатором категорії. */
public final class CategoryFilterStrategy implements ExpenseFilterStrategy {
    private final long categoryId;
    /** Створює фільтр для додатного ідентифікатора категорії. */
    public CategoryFilterStrategy(long categoryId) {
        if (categoryId < 1) throw new IllegalArgumentException("Category id must be positive");
        this.categoryId = categoryId;
    }
    /** Повертає лише витрати, що належать вибраній категорії. */
    @Override public List<Expense> filter(List<Expense> expenses) {
        return Objects.requireNonNull(expenses).stream().filter(item -> Objects.equals(item.category().id(), categoryId))
                .collect(Collectors.toList());
    }
}
