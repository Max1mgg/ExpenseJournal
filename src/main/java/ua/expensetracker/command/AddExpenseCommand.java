package ua.expensetracker.command;

import java.util.Objects;
import ua.expensetracker.model.Expense;
import ua.expensetracker.service.ExpenseService;

/** Інкапсулює додавання витрати як команду з підтримкою скасування. */
public final class AddExpenseCommand implements Command {
    private final ExpenseService service;
    private final Expense expense;
    private boolean executed;
    /** Створює команду для додавання заданої витрати через сервіс. */
    public AddExpenseCommand(ExpenseService service, Expense expense) {
        this.service = Objects.requireNonNull(service); this.expense = Objects.requireNonNull(expense);
    }
    /** Додає витрату та забороняє повторне виконання цієї команди. */
    @Override public void execute() {
        if (executed) throw new IllegalStateException("Command has already been executed");
        service.add(expense);
        executed = true;
    }
    /** Видаляє раніше додану витрату та повертає команду у початковий стан. */
    @Override public void undo() {
        if (!executed) throw new IllegalStateException("Command has not been executed");
        service.remove(expense.id());
        executed = false;
    }
}
