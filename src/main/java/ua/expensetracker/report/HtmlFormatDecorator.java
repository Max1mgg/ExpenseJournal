package ua.expensetracker.report;

import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;

public final class HtmlFormatDecorator extends ReportDecorator {
    public HtmlFormatDecorator(Report report) { super(report); }
    @Override public String render() {
        String rows = expenses().stream().map(this::row).collect(Collectors.joining());
        return "<table><thead><tr><th>date</th><th>amount</th><th>currency</th><th>category</th></tr></thead><tbody>"
                + rows + "</tbody></table>";
    }
    private String row(Expense expense) {
        return "<tr><td>" + escape(expense.date().toString()) + "</td><td>"
                + expense.money().amount().toPlainString() + "</td><td>"
                + escape(expense.money().currency().getCurrencyCode()) + "</td><td>"
                + escape(expense.category().name()) + "</td></tr>";
    }
    private String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
