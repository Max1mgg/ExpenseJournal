package ua.expensetracker.command;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;
import ua.expensetracker.repository.memory.InMemoryRepository;
import ua.expensetracker.service.ExpenseService;
import ua.expensetracker.model.Wallet;

/** Перевіряє історію команд і повернення зміненого балансу після скасування. */
class CommandHistoryTest {
    /** Переконується, що скасування останньої команди видаляє витрату та відновлює баланс. */
    @Test
    void undoRemovesMostRecentlyAddedExpense() {
        InMemoryRepository<Expense> repository = new InMemoryRepository<>();
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        wallets.save(new Wallet(1L, 1L, "Готівка", Currency.getInstance("UAH"),
                new Money(new BigDecimal("20"), Currency.getInstance("UAH"))));
        ExpenseService service = new ExpenseService(repository, wallets);
        Expense expense = Expense.builder().id(1L).userId(1L).walletId(1L)
                .money(new Money(BigDecimal.TEN, Currency.getInstance("UAH")))
                .date(LocalDate.now()).category(new Category(1L, 1L, null, "Їжа")).build();
        CommandHistory history = new CommandHistory();
        history.execute(new AddExpenseCommand(service, expense));

        assertThat(repository.findById(1L)).contains(expense);
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("10.00");
        assertThat(history.undoLast()).isTrue();
        assertThat(repository.findById(1L)).isEmpty();
        assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("20.00");
        assertThat(history.undoLast()).isFalse();
    }
}
