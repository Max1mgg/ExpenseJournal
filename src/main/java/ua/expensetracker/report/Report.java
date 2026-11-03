package ua.expensetracker.report;

import java.util.List;
import ua.expensetracker.model.Expense;

public interface Report {
    List<Expense> expenses();
    String render();
}
