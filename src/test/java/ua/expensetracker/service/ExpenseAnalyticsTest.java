package ua.expensetracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.model.Money;

class ExpenseAnalyticsTest {
    @Test
    void groupsConfirmedExpensesByCategoryAndCurrency() {
        Category food = new Category(1L, 1L, null, "Їжа");
        List<Expense> expenses = List.of(expense(1, food, "10", "UAH", ExpenseStatus.CONFIRMED),
                expense(2, food, "5", "UAH", ExpenseStatus.CONFIRMED),
                expense(3, food, "2", "USD", ExpenseStatus.CONFIRMED),
                expense(4, food, "50", "UAH", ExpenseStatus.PLANNED));

        var totals = new ExpenseAnalytics().sumByCategory(expenses);

        assertThat(totals).hasSize(2);
        assertThat(totals).anySatisfy(total -> {
            assertThat(total.currency()).isEqualTo(Currency.getInstance("UAH"));
            assertThat(total.amount()).isEqualByComparingTo("15.00");
        });
    }

    private Expense expense(int id, Category category, String amount, String currency, ExpenseStatus status) {
        return Expense.builder().id((long) id).userId(1L).walletId(1L).category(category)
                .money(new Money(new BigDecimal(amount), Currency.getInstance(currency)))
                .date(LocalDate.now()).status(status).build();
    }
}
