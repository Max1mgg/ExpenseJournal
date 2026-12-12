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

/** Перевіряє зведення, групування та відсоткові зміни витрат. */
class ExpenseAnalyticsTest {
    /** Перевіряє суму, кількість, середнє за день і зміну відносно попереднього місяця. */
    @Test
    void summarizeCalculatesCurrentMonthTotalsAverageAndChange() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        Category food = new Category(1L, 1L, null, "Їжа");
        var summary = new ExpenseAnalytics().summarize(List.of(
                expense(1, food, "100", "UAH", ExpenseStatus.CONFIRMED, today),
                expense(2, food, "50", "UAH", ExpenseStatus.CONFIRMED, today.minusDays(3)),
                expense(3, food, "100", "UAH", ExpenseStatus.CONFIRMED, LocalDate.of(2026, 11, 20))),
                Currency.getInstance("UAH"), new DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)),
                new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)), today);

        assertThat(summary.total()).isEqualByComparingTo("150.00");
        assertThat(summary.count()).isEqualTo(2);
        assertThat(summary.dailyAverage()).isEqualByComparingTo("25.00");
        assertThat(summary.changePercent()).isEqualByComparingTo("50.0");
    }

    /** Перевіряє групування підтверджених витрат окремо за категорією та валютою. */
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

    /** Перевіряє сортування категорій за сумою та обчислення їхніх часток у валюті. */
    @Test
    void categoryTotalsAreDescendingAndIncludeCurrencyShare() {
        Category small = new Category(10L, 1L, null, "Small");
        Category large = new Category(11L, 1L, null, "Large");
        var totals = new ExpenseAnalytics().sumByCategory(List.of(
                expense(1, small, "25", "UAH", ExpenseStatus.CONFIRMED),
                expense(2, large, "75", "UAH", ExpenseStatus.CONFIRMED)));
        assertThat(totals).extracting(ExpenseAnalytics.CategoryTotal::categoryName).containsExactly("Large", "Small");
        assertThat(totals).extracting(ExpenseAnalytics.CategoryTotal::sharePercent)
                .containsExactly(new BigDecimal("75.00"), new BigDecimal("25.00"));
    }

    /** Переконується, що для порожнього попереднього періоду відсоткова зміна не визначена. */
    @Test
    void summaryHasNoChangeWhenPreviousPeriodHasNoExpenses() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        var summary = new ExpenseAnalytics().summarize(List.of(
                        expense(1, new Category(1L, 1L, null, "Їжа"), "20", "UAH", ExpenseStatus.CONFIRMED, today)),
                Currency.getInstance("UAH"), new DateRange(LocalDate.of(2026, 12, 1), today),
                new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)), today);

        assertThat(summary.changePercent()).isNull();
    }

    /** Перевіряє середнє за всі дні завершеного періоду та підсумок усієї історії. */
    @Test
    void summaryUsesAllDaysForAnEndedPeriodAndSupportsAllHistory() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        Category food = new Category(1L, 1L, null, "Їжа");
        List<Expense> expenses = List.of(
                expense(1, food, "30", "UAH", ExpenseStatus.CONFIRMED, LocalDate.of(2026, 11, 1)),
                expense(2, food, "60", "UAH", ExpenseStatus.CONFIRMED, LocalDate.of(2026, 11, 30)),
                expense(3, food, "10", "UAH", ExpenseStatus.CONFIRMED, today));
        ExpenseAnalytics analytics = new ExpenseAnalytics();

        var ended = analytics.summarize(expenses, Currency.getInstance("UAH"),
                new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)), null, today);
        var all = analytics.summarize(expenses, Currency.getInstance("UAH"), null, null, today);

        assertThat(ended.total()).isEqualByComparingTo("90.00");
        assertThat(ended.dailyAverage()).isEqualByComparingTo("3.00");
        assertThat(ended.changePercent()).isNull();
        assertThat(all.total()).isEqualByComparingTo("100.00");
        assertThat(all.count()).isEqualTo(3);
        assertThat(all.dailyAverage()).isEqualByComparingTo("2.78");
    }

    /** Створює тестову витрату з поточною датою. */
    private Expense expense(int id, Category category, String amount, String currency, ExpenseStatus status) {
        return expense(id, category, amount, currency, status, LocalDate.now());
    }

    /** Створює тестову витрату з указаною датою та статусом. */
    private Expense expense(int id, Category category, String amount, String currency, ExpenseStatus status, LocalDate date) {
        return Expense.builder().id((long) id).userId(1L).walletId(1L).category(category)
                .money(new Money(new BigDecimal(amount), Currency.getInstance(currency)))
                .date(date).status(status).build();
    }
}
