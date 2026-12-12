package ua.expensetracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.model.Money;

/** Перевіряє фільтрацію та розподіл витрат за категоріями у звіті. */
class ExpenseAnalyticsBreakdownTest {
    private final ExpenseAnalytics analytics = new ExpenseAnalytics();
    private final DateRange range = new DateRange(LocalDate.of(2024, 3, 5), LocalDate.of(2024, 3, 7));

    /** Перевіряє включні межі періоду, статуси витрат і фільтр валюти. */
    @Test
    void includesRangeBoundariesAndOnlyConfirmedExpensesInRequestedCurrency() {
        Category food = category(1, "Їжа");
        Category home = category(2, "Дім");
        var result = analytics.categoryBreakdown(List.of(
                expense(1, food, "10", "UAH", ExpenseStatus.CONFIRMED, range.from()),
                expense(2, home, "20", "UAH", ExpenseStatus.CONFIRMED, range.to()),
                expense(3, food, "100", "UAH", ExpenseStatus.CONFIRMED, range.from().minusDays(1)),
                expense(4, food, "100", "UAH", ExpenseStatus.CONFIRMED, range.to().plusDays(1)),
                expense(5, food, "90", "UAH", ExpenseStatus.CANCELLED, range.from()),
                expense(6, home, "80", "UAH", ExpenseStatus.PLANNED, range.to()),
                expense(7, food, "70", "USD", ExpenseStatus.CONFIRMED, range.from())),
                range, Currency.getInstance("UAH"));

        assertThat(result.total()).isEqualByComparingTo("30.00");
        assertThat(result.slices()).extracting(ExpenseAnalytics.Slice::categoryId).containsExactly(2L, 1L);
        assertThat(result.slices()).extracting(ExpenseAnalytics.Slice::amount)
                .containsExactly(new BigDecimal("20.00"), new BigDecimal("10.00"));
        assertThat(result.slices()).extracting(ExpenseAnalytics.Slice::sharePercent)
                .containsExactly(new BigDecimal("66.67"), new BigDecimal("33.33"));
    }

    /** Переконується, що сума відсоткових часток дорівнює рівно ста відсоткам. */
    @Test
    void largestRemainderSharesSumExactlyToOneHundredPercent() {
        List<Expense> expenses = List.of(
                expense(1, category(1, "A"), "1", "UAH", ExpenseStatus.CONFIRMED, range.from()),
                expense(2, category(2, "B"), "1", "UAH", ExpenseStatus.CONFIRMED, range.from()),
                expense(3, category(3, "C"), "1", "UAH", ExpenseStatus.CONFIRMED, range.from()));

        var result = analytics.categoryBreakdown(expenses, range, Currency.getInstance("UAH"));

        assertThat(result.slices()).extracting(ExpenseAnalytics.Slice::sharePercent)
                .containsExactly(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"));
        assertThat(result.slices().stream().map(ExpenseAnalytics.Slice::sharePercent)
                .reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualTo(new BigDecimal("100.00"));
    }

    /** Перевіряє об’єднання категорій після перших семи в категорію «Інші». */
    @Test
    void combinesCategoriesAfterTheFirstSevenIntoOthers() {
        List<Expense> expenses = new ArrayList<>();
        for (int id = 1; id <= 9; id++) {
            expenses.add(expense(id, category(id, "Категорія " + id), Integer.toString(id), "UAH",
                    ExpenseStatus.CONFIRMED, range.from()));
        }

        var result = analytics.categoryBreakdown(expenses, range, Currency.getInstance("UAH"));

        assertThat(result.slices()).hasSize(8);
        assertThat(result.slices().getLast().categoryId()).isNull();
        assertThat(result.slices().getLast().name()).isEqualTo("Інші");
        assertThat(result.slices().getLast().amount()).isEqualByComparingTo("3.00");
    }

    /** Перевіряє нульовий підсумок і порожній список часток для порожнього періоду. */
    @Test
    void emptyPeriodReturnsZeroAndNoSlices() {
        var result = analytics.categoryBreakdown(List.of(
                expense(1, category(1, "Їжа"), "1", "USD", ExpenseStatus.CONFIRMED, range.from())),
                range, Currency.getInstance("UAH"));

        assertThat(result.total()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.slices()).isEmpty();
    }

    /** Перевіряє, що відсутній діапазон включає всі підтверджені витрати потрібної валюти. */
    @Test
    void nullRangeIncludesAllConfirmedExpensesInTheRequestedCurrency() {
        var result = analytics.categoryBreakdown(List.of(
                expense(1, category(1, "Їжа"), "10", "UAH", ExpenseStatus.CONFIRMED, range.from()),
                expense(2, category(2, "Дім"), "20", "UAH", ExpenseStatus.CONFIRMED, range.to().plusDays(10)),
                expense(3, category(3, "Інше"), "50", "USD", ExpenseStatus.CONFIRMED, range.from()),
                expense(4, category(4, "Заплановано"), "70", "UAH", ExpenseStatus.PLANNED, range.from())),
                null, Currency.getInstance("UAH"));

        assertThat(result.total()).isEqualByComparingTo("30.00");
        assertThat(result.slices()).extracting(ExpenseAnalytics.Slice::name).containsExactly("Дім", "Їжа");
    }

    /** Створює тестову категорію користувача. */
    private static Category category(long id, String name) { return new Category(id, 1, null, name); }

    /** Створює тестову витрату з указаними категорією, сумою, валютою, статусом і датою. */
    private static Expense expense(long id, Category category, String amount, String currency,
                                  ExpenseStatus status, LocalDate date) {
        return Expense.builder().id(id).userId(1).walletId(1).category(category).date(date).status(status)
                .money(new Money(new BigDecimal(amount), Currency.getInstance(currency))).build();
    }
}
