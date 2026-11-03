package ua.expensetracker.command;

import java.util.Objects;
import ua.expensetracker.structure.CustomLinkedList;

public final class CommandHistory {
    private final CustomLinkedList<Command> commands = new CustomLinkedList<>();
    public void execute(Command command) {
        Objects.requireNonNull(command).execute();
        commands.add(command);
    }
    public boolean undoLast() {
        if (commands.isEmpty()) return false;
        commands.removeLast().undo();
        return true;
    }
    public int size() { return commands.size(); }
}
