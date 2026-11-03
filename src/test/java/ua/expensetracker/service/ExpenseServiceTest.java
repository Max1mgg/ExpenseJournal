package ua.expensetracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.memory.InMemoryRepository;
import ua.expensetracker.repository.Repository;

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

    @Test
    void restoresWalletBalanceWhenRepositorySaveFails() {
        Currency uah = Currency.getInstance("UAH");
        Repository<Expense> failingRepository = new Repository<>() {
            @Override public Expense save(Expense expense) { throw new IllegalStateException("simulated database failure"); }
            @Override public Optional<Expense> findById(Long id) { return Optional.empty(); }
            @Override public List<Expense> findAll() { return List.of(); }
            @Override public boolean deleteById(Long id) { return false; }
        };
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        Wallet wallet = new Wallet(1L, 1L, "Готівка", uah, new Money(new BigDecimal("50"), uah));
        wallets.save(wallet);
        Expense expense = Expense.builder().id(1L).userId(1L).walletId(1L)
                .money(new Money(new BigDecimal("5"), uah)).date(LocalDate.now())
                .category(new Category(1L, 1L, null, "Їжа")).build();

        assertThatThrownBy(() -> new ExpenseService(failingRepository, wallets).add(expense))
                .isInstanceOf(IllegalStateException.class);
        assertThat(wallet.balance().amount()).isEqualByComparingTo("50.00");
    }
}
