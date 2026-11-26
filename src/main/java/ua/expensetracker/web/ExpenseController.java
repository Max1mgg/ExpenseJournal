package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.DateTimeException;
import java.util.List;
import ua.expensetracker.model.Expense;
import ua.expensetracker.service.ExpenseService;

public final class ExpenseController implements WebController {
    private final ExpenseService service;

    public ExpenseController(ExpenseService service) {
        this.service = java.util.Objects.requireNonNull(service);
    }

    @Override public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = (Long) request.getSession(false).getAttribute(AuthFilter.USER_ID_ATTRIBUTE);
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            try {
                BigDecimal amount = new BigDecimal(request.getParameter("amount"));
                String description = request.getParameter("description");
                LocalDate date = LocalDate.parse(request.getParameter("date"));
                long categoryId = Long.parseLong(request.getParameter("category"));
                service.addForUser(userId, amount, date, categoryId, description);
                response.sendRedirect(request.getContextPath() + "/dashboard");
            } catch (IllegalArgumentException | DateTimeException exception) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
            }
            return;
        }
        response.setContentType("text/html;charset=UTF-8");
        List<Expense> ownExpenses = service.findForUser(userId);
        String options = service.categoriesForUser(userId).stream()
                .map(item -> "<option value='" + item.id() + "'>" + escape(item.name()) + "</option>")
                .collect(java.util.stream.Collectors.joining());
        response.getWriter().write("<h1>Журнал витрат</h1><form method='post'><input name='amount' type='number' step='0.01' min='0.01' required>"
                + "<input name='date' type='date' required><select name='category' required>" + options + "</select>"
                + "<input name='description' maxlength='255'><button>Додати витрату</button></form><ul>"
                + ownExpenses.stream().map(item -> "<li>" + item.date() + " — " + escape(item.category().name()) + " — " + item.money().amount().toPlainString() + " " + item.money().currency().getCurrencyCode() + " — "
                        + escape(item.description() == null ? "Без опису" : item.description()) + "</li>").collect(java.util.stream.Collectors.joining())
                + "</ul><a href='/reports'>Звіти</a> <a href='/logout'>Вийти</a>");
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
