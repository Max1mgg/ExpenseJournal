package ua.expensetracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.memory.InMemoryRepository;

class ExpenseServiceTest {
    @Test
    void savesExpenseAndUpdatesWalletBalance() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Expense> expenses = new InMemoryRepository<>();
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        Wallet wallet = new Wallet(1L, 1L, "Готівка", uah,
                new Money(new BigDecimal("100"), uah));
        wallets.save(wallet);
        ExpenseService service = new ExpenseService(expenses, wallets);
        Expense expense = Expense.builder().id(1L).userId(1L).walletId(1L)
                .money(new Money(new BigDecimal("25"), uah)).date(LocalDate.now())
                .category(new Category(1L, 1L, null, "Їжа")).build();

        service.add(expense);

        assertThat(expenses.findById(1L)).contains(expense);
        assertThat(wallet.balance().amount()).isEqualByComparingTo("75.00");
    }

    @Test
    void refusesExpenseWhenBalanceIsTooSmall() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Expense> expenses = new InMemoryRepository<>();
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        wallets.save(new Wallet(1L, 1L, "Готівка", uah, new Money(BigDecimal.ONE, uah)));
        ExpenseService service = new ExpenseService(expenses, wallets);
        Expense expense = Expense.builder().id(1L).userId(1L).walletId(1L)
                .money(new Money(BigDecimal.TEN, uah)).date(LocalDate.now())
                .category(new Category(1L, 1L, null, "Їжа")).build();

        assertThatThrownBy(() -> service.add(expense)).isInstanceOf(IllegalArgumentException.class);
        assertThat(expenses.findAll()).isEmpty();
    }
}
