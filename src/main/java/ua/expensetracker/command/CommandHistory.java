package ua.expensetracker.command;

import java.util.Objects;
import ua.expensetracker.structure.CustomLinkedList;

/** Зберігає виконані команди та дозволяє скасувати останню. */
public final class CommandHistory {
    private final CustomLinkedList<Command> commands = new CustomLinkedList<>();
    /** Виконує команду та додає її до історії після успішного виконання. */
    public void execute(Command command) {
        Objects.requireNonNull(command).execute();
        commands.add(command);
    }
    /** Скасовує останню команду або повертає false, якщо історія порожня. */
    public boolean undoLast() {
        if (commands.isEmpty()) return false;
        commands.removeLast().undo();
        return true;
    }
    /** Повертає кількість команд у історії. */
    public int size() { return commands.size(); }
}
