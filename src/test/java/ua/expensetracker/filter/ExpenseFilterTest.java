package ua.expensetracker.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;

/** Перевіряє стратегії фільтрації витрат за датою, сумою та категорією. */
class ExpenseFilterTest {
    /** Створює тестову витрату з указаною сумою та днем січня. */
    private Expense expense(String amount, int day) {
        return Expense.builder().id((long) day).userId(1L).walletId(1L)
                .money(new Money(new BigDecimal(amount), Currency.getInstance("UAH")))
                .date(LocalDate.of(2026, 1, day)).category(new Category(1L, 1L, null, "Їжа")).build();
    }

    /** Перевіряє, що кожна стратегія повертає лише відповідні витрати. */
    @Test
    void strategiesFilterByDateAmountAndCategory() {
        List<Expense> expenses = List.of(expense("10", 1), expense("100", 2));
        assertThat(new DateFilterStrategy(LocalDate.of(2026, 1, 2), null).filter(expenses)).hasSize(1);
        assertThat(new AmountFilterStrategy(new BigDecimal("50"), null).filter(expenses)).hasSize(1);
        assertThat(new CategoryFilterStrategy(1L).filter(expenses)).hasSize(2);
    }
}
