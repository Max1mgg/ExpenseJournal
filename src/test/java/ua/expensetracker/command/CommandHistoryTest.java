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

class CommandHistoryTest {
    @Test
    void undoRemovesMostRecentlyAddedExpense() {
        InMemoryRepository<Expense> repository = new InMemoryRepository<>();
        Expense expense = Expense.builder().id(1L).userId(1L).walletId(1L)
                .money(new Money(BigDecimal.TEN, Currency.getInstance("UAH")))
                .date(LocalDate.now()).category(new Category(1L, 1L, null, "Їжа")).build();
        CommandHistory history = new CommandHistory();
        history.execute(new AddExpenseCommand(repository, expense));

        assertThat(repository.findById(1L)).contains(expense);
        assertThat(history.undoLast()).isTrue();
        assertThat(repository.findById(1L)).isEmpty();
        assertThat(history.undoLast()).isFalse();
    }
}
