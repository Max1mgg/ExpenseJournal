package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.service.ExpenseAnalytics;
import ua.expensetracker.service.ExpenseService;

/** Renders confirmed expense totals grouped by category for the signed-in user. */
public final class ReportController implements WebController {
    private final ExpenseService expenses;
    private final ExpenseAnalytics analytics;

    public ReportController(ExpenseService expenses, ExpenseAnalytics analytics) {
        this.expenses = Objects.requireNonNull(expenses);
        this.analytics = Objects.requireNonNull(analytics);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        long userId = (Long) request.getSession(false).getAttribute(AuthFilter.USER_ID_ATTRIBUTE);
        String rows = analytics.sumByCategory(expenses.findForUser(userId)).stream()
                .map(total -> "<tr><td>" + escape(total.categoryName()) + "</td><td>"
                        + total.amount().toPlainString() + " " + total.currency().getCurrencyCode() + "</td></tr>")
                .collect(Collectors.joining());
        response.getWriter().write("<!doctype html><html lang='uk'><meta charset='UTF-8'><h1>Звіти</h1>"
                + "<table><thead><tr><th>Категорія</th><th>Сума</th></tr></thead><tbody>" + rows
                + "</tbody></table><a href='/dashboard'>До витрат</a>");
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
