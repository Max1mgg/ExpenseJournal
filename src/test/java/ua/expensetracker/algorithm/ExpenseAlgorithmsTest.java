package ua.expensetracker.algorithm;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;
import ua.expensetracker.structure.ExpenseBst;

/** Перевіряє сортування, пошук і обхід дерева витрат. */
class ExpenseAlgorithmsTest {
    /** Створює тестову витрату з указаною сумою та днем січня. */
    private Expense expense(String amount, int day) {
        return Expense.builder().id((long) day).userId(1L).walletId(1L)
                .money(new Money(new BigDecimal(amount), Currency.getInstance("UAH")))
                .date(LocalDate.of(2026, 1, day))
                .category(new Category(1L, 1L, null, "Інше"))
                .build();
    }

    /** Перевіряє сортування за датою, упорядкування сум і пошук наявного значення. */
    @Test
    void mergeSortsByDateAndBinarySearchFindsAmountRange() {
        List<Expense> sorted = ExpenseAlgorithms.mergeSortByDate(
                List.of(expense("30", 3), expense("10", 1), expense("20", 2)));
        assertThat(sorted).extracting(item -> item.date().getDayOfMonth()).containsExactly(1, 2, 3);
        List<Expense> byAmount = ExpenseAlgorithms.sortByAmount(List.of(
                expense("30", 3), expense("10", 1), expense("20", 2)));
        assertThat(ExpenseAlgorithms.binarySearchAmount(byAmount, new BigDecimal("20"))).isEqualTo(1);
    }

    /** Перевіряє обробку відсутньої суми та симетричний обхід дерева за сумою. */
    @Test
    void binarySearchReturnsMinusOneWhenAbsentAndBstTraversesInOrder() {
        List<Expense> values = List.of(expense("30", 3), expense("10", 1), expense("20", 2));
        assertThat(ExpenseAlgorithms.binarySearchAmount(ExpenseAlgorithms.sortByAmount(values),
                new BigDecimal("99"))).isEqualTo(-1);
        ExpenseBst tree = new ExpenseBst();
        values.forEach(tree::add);
        assertThat(tree.inOrder()).extracting(item -> item.money().amount())
                .containsExactly(new BigDecimal("10.00"), new BigDecimal("20.00"), new BigDecimal("30.00"));
    }
}
