package ua.expensetracker.command;

import java.util.Objects;
import ua.expensetracker.model.Expense;
import ua.expensetracker.repository.memory.InMemoryRepository;

public final class AddExpenseCommand implements Command {
    private final InMemoryRepository<Expense> repository;
    private final Expense expense;
    private boolean executed;
    public AddExpenseCommand(InMemoryRepository<Expense> repository, Expense expense) {
        this.repository = Objects.requireNonNull(repository); this.expense = Objects.requireNonNull(expense);
    }
    @Override public void execute() {
        if (executed) throw new IllegalStateException("Command has already been executed");
        repository.save(expense);
        executed = true;
    }
    @Override public void undo() {
        if (!executed) throw new IllegalStateException("Command has not been executed");
        repository.deleteById(expense.id());
        executed = false;
    }
}
