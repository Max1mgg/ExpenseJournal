package ua.expensetracker.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import org.junit.jupiter.api.Test;

/** Перевіряє створення витрати та валідацію її полів і категорій. */
class ExpenseTest {
    private final Currency uah = Currency.getInstance("UAH");

    /** Перевіряє типові значення витрати та нормалізацію необов’язкового опису. */
    @Test
    void builderCreatesExpenseWithDefaultsAndOptionalFields() {
        Category category = new Category(1L, 7L, null, "Продукти");
        Expense expense = Expense.builder()
                .id(10L).userId(7L).walletId(4L)
                .money(new Money(new BigDecimal("25.50"), uah))
                .date(LocalDate.of(2026, 1, 2)).category(category)
                .description(" хліб ").build();

        assertThat(expense.status()).isEqualTo(ExpenseStatus.CONFIRMED);
        assertThat(expense.description()).isEqualTo("хліб");
        assertThat(expense.money().amount()).isEqualByComparingTo("25.50");
    }

    /** Перевіряє, що підтверджена витрата не може мати майбутню дату. */
    @Test
    void confirmedExpenseCannotHaveFutureDate() {
        assertThatThrownBy(() -> Expense.builder().userId(1L).walletId(1L)
                .money(new Money(BigDecimal.ONE, uah)).date(LocalDate.now().plusDays(1))
                .category(new Category(1L, 1L, null, "Інше")).build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** Перевіряє відхилення нульової суми та некоректної назви тегу. */
    @Test
    void validatesAmountAndTags() {
        assertThatThrownBy(() -> Expense.builder().userId(1L).walletId(1L)
                .money(new Money(BigDecimal.ZERO, uah)).date(LocalDate.now())
                .category(new Category(1L, 1L, null, "Інше")).build())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Tag(1L, 1L, "two words"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** Перевіряє належність підкатегорії вибраній батьківській категорії. */
    @Test
    void subcategoryMustBelongToChosenCategory() {
        Category food = new Category(1L, 1L, null, "Продукти");
        Category transport = new Category(2L, 1L, null, "Транспорт");
        Category supermarket = new Category(3L, 1L, 1L, "Супермаркет");
        Expense expense = Expense.builder().userId(1L).walletId(1L)
                .money(new Money(BigDecimal.ONE, uah)).date(LocalDate.now())
                .category(food).subcategory(supermarket).build();

        assertThat(expense.subcategoryId()).isEqualTo(3L);
        assertThatThrownBy(() -> Expense.builder().userId(1L).walletId(1L)
                .money(new Money(BigDecimal.ONE, uah)).date(LocalDate.now())
                .category(transport).subcategory(supermarket).build())
                .isInstanceOf(IllegalArgumentException.class);
    }
}
