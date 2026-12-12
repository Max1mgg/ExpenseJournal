package ua.expensetracker.report;

import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;
import ua.expensetracker.util.CsvSanitizer;

/** Додає до звіту форматування у вигляді CSV-таблиці. */
public final class CsvFormatDecorator extends ReportDecorator {
    /** Обгортає звіт, який буде представлено у форматі CSV. */
    public CsvFormatDecorator(Report report) { super(report); }
    /** Формує CSV-таблицю з витратами вкладеного звіту. */
    @Override public String render() {
        return "date,amount,currency,category\n" + expenses().stream().map(this::row).collect(Collectors.joining("\n"));
    }
    /** Перетворює одну витрату на CSV-рядок. */
    private String row(Expense expense) {
        return csv(expense.date().toString()) + "," + expense.money().amount().toPlainString() + ","
                + csv(expense.money().currency().getCurrencyCode()) + "," + csv(CsvSanitizer.sanitize(expense.category().name()));
    }
    /** Екранує значення за правилами CSV. */
    private String csv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
