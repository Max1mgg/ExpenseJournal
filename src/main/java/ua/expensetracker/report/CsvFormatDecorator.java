package ua.expensetracker.report;

import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;

public final class CsvFormatDecorator extends ReportDecorator {
    public CsvFormatDecorator(Report report) { super(report); }
    @Override public String render() {
        return "date,amount,currency,category\n" + expenses().stream().map(this::row).collect(Collectors.joining("\n"));
    }
    private String row(Expense expense) {
        return csv(expense.date().toString()) + "," + expense.money().amount().toPlainString() + ","
                + csv(expense.money().currency().getCurrencyCode()) + "," + csv(expense.category().name());
    }
    private String csv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
