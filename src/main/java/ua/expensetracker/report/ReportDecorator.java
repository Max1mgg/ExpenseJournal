package ua.expensetracker.report;

import java.util.List;
import java.util.Objects;
import ua.expensetracker.model.Expense;

/** Надає базову реалізацію декоратора, що делегує доступ до вкладеного звіту. */
public abstract class ReportDecorator implements Report {
    protected final Report report;
    /** Створює декоратор для наявного звіту. */
    protected ReportDecorator(Report report) { this.report = Objects.requireNonNull(report); }
    /** Повертає витрати вкладеного звіту без змін. */
    @Override public List<Expense> expenses() { return report.expenses(); }
}
