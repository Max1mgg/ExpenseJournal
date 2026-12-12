package ua.expensetracker.command;

/** Визначає операцію, яку можна виконати та скасувати. */
public interface Command {
    /** Виконує команду. */
    void execute();
    /** Скасовує виконану команду. */
    void undo();
}
