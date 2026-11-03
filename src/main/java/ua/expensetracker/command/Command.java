package ua.expensetracker.command;

public interface Command {
    void execute();
    void undo();
}
