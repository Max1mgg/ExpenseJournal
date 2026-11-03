package ua.expensetracker.report;

import java.util.List;
import java.util.Objects;
import ua.expensetracker.model.Expense;

public abstract class ReportDecorator implements Report {
    protected final Report report;
    protected ReportDecorator(Report report) { this.report = Objects.requireNonNull(report); }
    @Override public List<Expense> expenses() { return report.expenses(); }
}
