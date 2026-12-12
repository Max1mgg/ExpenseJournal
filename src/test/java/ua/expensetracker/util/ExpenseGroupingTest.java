package ua.expensetracker.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;

/** Перевіряє групування витрат за роком і місяцем їхньої дати. */
class ExpenseGroupingTest {
    /** Переконується, що витрати розподіляються за відповідними календарними місяцями. */
    @Test
    void groupsExpensesByYearAndMonth() {
        Category category = new Category(1L, 1L, null, "Інше");
        List<Expense> expenses = List.of(expense(category, 2026, 1, 2), expense(category, 2026, 1, 15),
                expense(category, 2026, 2, 1));

        assertThat(ExpenseGrouping.groupByMonth(expenses))
                .containsEntry(YearMonth.of(2026, 1), List.of(expenses.get(0), expenses.get(1)))
                .containsEntry(YearMonth.of(2026, 2), List.of(expenses.get(2)));
    }

    /** Створює тестову витрату для заданої календарної дати. */
    private Expense expense(Category category, int year, int month, int day) {
        return Expense.builder().id((long) day).userId(1L).walletId(1L)
                .money(new Money(BigDecimal.ONE, Currency.getInstance("UAH")))
                .date(LocalDate.of(year, month, day)).category(category).build();
    }
}
