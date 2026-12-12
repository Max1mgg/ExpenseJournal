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

/** Перевіряє бізнес-операції витрат і синхронізацію їхніх сум із балансом. */
class ExpenseServiceTest {
    /** Перевіряє вибір основного гаманця за власником, а не за збігом ідентифікаторів. */
    @Test
    void resolvesTheUsersWalletByOwnerInsteadOfAssumingMatchingIds() {
        var uah = Currency.getInstance("UAH");
        var expenses = new InMemoryRepository<Expense>();
        var wallets = new InMemoryRepository<Wallet>();
        var categories = new InMemoryRepository<Category>();
        wallets.save(new Wallet(71L, 7L, "Primary", uah, new Money(new BigDecimal("100.00"), uah)));
        categories.save(new Category(17L, 7L, null, "Food"));
        Expense result = new ExpenseService(expenses, wallets, categories)
                .addForUser(7L, new BigDecimal("12.50"), LocalDate.now(), 17L, "Lunch");
        assertThat(result.walletId()).isEqualTo(71L);
        assertThat(expenses.findById(result.id())).contains(result);
        assertThat(wallets.findById(71L).orElseThrow().balance().amount()).isEqualByComparingTo("87.50");
    }

    /** Перевіряє масове видалення лише власних витрат і повернення їхніх коштів. */
    @Test
    void removeManyForUserDeletesOnlyOwnedExpenses() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Expense> expenses = new InMemoryRepository<>();
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        Wallet wallet = new Wallet(1L, 1L, "Готівка", uah, new Money(new BigDecimal("100"), uah));
        wallets.save(wallet);
        Category firstCategory = new Category(1L, 1L, null, "Їжа");
        Category secondCategory = new Category(2L, 2L, null, "Транспорт");
        expenses.save(expense(1L, 1L, firstCategory));
        expenses.save(expense(2L, 1L, firstCategory));
        expenses.save(expense(3L, 1L, firstCategory));
        expenses.save(expense(4L, 2L, secondCategory));
        ExpenseService service = new ExpenseService(expenses, wallets);

        assertThat(service.removeManyForUser(1L, List.of(1L, 2L, 4L, 99L, 1L))).isEqualTo(2);
        assertThat(expenses.findAll()).extracting(Expense::id).containsExactlyInAnyOrder(3L, 4L);
        assertThat(wallet.balance().amount()).isEqualByComparingTo("120.00");
        assertThatThrownBy(() -> service.removeManyForUser(1L, List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Оберіть хоча б одну витрату");
        assertThatThrownBy(() -> service.removeManyForUser(1L, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Оберіть хоча б одну витрату");
    }

    /** Перевіряє збереження нової витрати та списання її суми з балансу. */
    @Test
    void savesExpenseAndDebitsWalletBalance() {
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

    /** Перевіряє відмову при перевищенні балансу без збереження витрати. */
    @Test
    void rejectsExpenseWhenItsAmountExceedsWalletBalance() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Expense> expenses = new InMemoryRepository<>();
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        wallets.save(new Wallet(1L, 1L, "Готівка", uah, new Money(BigDecimal.ONE, uah)));
        ExpenseService service = new ExpenseService(expenses, wallets);
        Expense expense = Expense.builder().id(1L).userId(1L).walletId(1L)
                .money(new Money(BigDecimal.TEN, uah)).date(LocalDate.now())
                .category(new Category(1L, 1L, null, "Їжа")).build();

        assertThatThrownBy(() -> service.add(expense)).hasMessageContaining("Недостатньо коштів");
        assertThat(expenses.findById(1L)).isEmpty();
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("1.00");
    }

    /** Переконується, що невдала спроба списання не змінює баланс гаманця. */
    @Test
    void walletBalanceRemainsUnchangedWhenWithdrawalExceedsBalance() {
        Currency uah = Currency.getInstance("UAH");
        Wallet wallet = new Wallet(1L, 1L, "Гаманець", uah, new Money(new BigDecimal("5.00"), uah));

        assertThatThrownBy(() -> wallet.withdraw(new Money(new BigDecimal("7.00"), uah)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Недостатньо коштів");
        assertThat(wallet.balance().amount()).isEqualByComparingTo("5.00");
    }

    /** Перевіряє відновлення балансу, коли збереження витрати завершується помилкою. */
    @Test
    void walletBalanceIsRolledBackWhenRepositorySaveFails() {
        Currency uah = Currency.getInstance("UAH");
        Repository<Expense> failingRepository = new Repository<>() {
            /** Імітує помилку бази під час збереження витрати. */
            @Override public Expense save(Expense expense) { throw new IllegalStateException("simulated database failure"); }
            /** Повертає порожній результат пошуку для тестового сховища. */
            @Override public Optional<Expense> findById(Long id) { return Optional.empty(); }
            /** Повертає порожній список для тестового сховища. */
            @Override public List<Expense> findAll() { return List.of(); }
            /** Повідомляє, що тестове сховище нічого не видалило. */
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

    /** Перевіряє відхилення сум із більш ніж двома десятковими знаками. */
    @Test
    void rejectsAmountsWithMoreThanTwoFractionalDigits() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Expense> expenses = new InMemoryRepository<>();
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        InMemoryRepository<Category> categories = new InMemoryRepository<>();
        wallets.save(new Wallet(1L, 1L, "Main", uah, new Money(new BigDecimal("100"), uah)));
        categories.save(new Category(1L, 1L, null, "Food"));
        ExpenseService service = new ExpenseService(expenses, wallets, categories);

        assertThatThrownBy(() -> service.addForUser(1L, new BigDecimal("0.004"), LocalDate.now(), 1L, "tiny"))
                .hasMessage("Сума може мати не більше двох знаків після коми");
        assertThatThrownBy(() -> service.addForUser(1L, new BigDecimal("1.234"), LocalDate.now(), 1L, "fraction"))
                .hasMessage("Сума може мати не більше двох знаків після коми");
        assertThat(expenses.findAll()).isEmpty();
    }

    /** Перевіряє коригування балансу при збільшенні, зменшенні й видаленні витрати. */
    @Test
    void updatesConfirmedExpenseByApplyingBothIncreaseAndRefundDifferences() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Expense> expenses = new InMemoryRepository<>();
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        InMemoryRepository<Category> categories = new InMemoryRepository<>();
        wallets.save(new Wallet(1L, 1L, "Main", uah, new Money(new BigDecimal("100"), uah)));
        categories.save(new Category(1L, 1L, null, "Food"));
        ExpenseService service = new ExpenseService(expenses, wallets, categories);
        Expense added = service.addForUser(1L, new BigDecimal("30"), LocalDate.now(), 1L, "Meal");
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("70.00");

        service.updateForUser(1L, added.id(), new BigDecimal("20"), LocalDate.now(), 1L, "Smaller meal");
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("80.00");
        service.updateForUser(1L, added.id(), new BigDecimal("25"), LocalDate.now(), 1L, "Larger meal");
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("75.00");
        assertThat(service.removeForUser(1L, added.id())).isTrue();
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("100.00");
    }

    /** Перевіряє відхилення витрати, що належить іншому користувачу. */
    @Test
    void rejectsAnExpenseOwnedByAnotherUser() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Expense> expenses = new InMemoryRepository<>();
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        wallets.save(new Wallet(1L, 1L, "Main", uah, new Money(BigDecimal.ZERO, uah)));
        ExpenseService service = new ExpenseService(expenses, wallets);
        Expense foreign = Expense.builder().id(1L).userId(2L).walletId(1L)
                .money(new Money(BigDecimal.ONE, uah)).date(LocalDate.now())
                .category(new Category(2L, 2L, null, "Food")).build();

        assertThatThrownBy(() -> service.add(foreign)).isInstanceOf(IllegalArgumentException.class);
        assertThat(expenses.findAll()).isEmpty();
    }

    /** Перевіряє, що редагування, видалення та повторення доступні лише власнику витрати. */
    @Test
    void editDeleteAndRepeatOperateOnlyOnTheOwnersExpenses() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Expense> expenses = new InMemoryRepository<>();
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        InMemoryRepository<Category> categories = new InMemoryRepository<>();
        wallets.save(new Wallet(1L, 1L, "Main", uah, new Money(new BigDecimal("100"), uah)));
        Category category = new Category(1L, 1L, null, "Food");
        categories.save(category);
        Expense original = Expense.builder().id(1L).userId(1L).walletId(1L).money(new Money(BigDecimal.TEN, uah))
                .date(LocalDate.now().minusDays(1)).category(category).description("Lunch").build();
        expenses.save(original);
        ExpenseService service = new ExpenseService(expenses, wallets, categories);

        assertThatThrownBy(() -> service.updateForUser(2L, 1L, BigDecimal.ONE, LocalDate.now(), 1L, "Other"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(service.removeForUser(2L, 1L)).isFalse();
        assertThatThrownBy(() -> service.repeatForUser(2L, 1L)).isInstanceOf(IllegalArgumentException.class);
        assertThat(expenses.findById(1L)).contains(original);

        Expense edited = service.updateForUser(1L, 1L, new BigDecimal("12.50"), LocalDate.now(), 1L, "Dinner");
        assertThat(edited.money().amount()).isEqualByComparingTo("12.50");
        assertThat(edited.description()).isEqualTo("Dinner");
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("97.50");
        Expense repeated = service.repeatForUser(1L, 1L);
        assertThat(repeated.id()).isNotEqualTo(1L);
        assertThat(repeated.date()).isEqualTo(LocalDate.now());
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("85.00");
        assertThat(service.removeForUser(1L, 1L)).isTrue();
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("97.50");
    }

    /** Створює тестову підтверджену витрату для заданого користувача. */
    private static Expense expense(long id, long userId, Category category) {
        Currency uah = Currency.getInstance("UAH");
        return Expense.builder().id(id).userId(userId).walletId(userId)
                .money(new Money(BigDecimal.TEN, uah)).date(LocalDate.now()).category(category).build();
    }
}
