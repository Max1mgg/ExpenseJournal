package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;
import ua.expensetracker.repository.Repository;
import ua.expensetracker.service.ExpenseService;

public final class ExpenseController implements WebController {
    private final Repository<Expense> expenses;
    private final ExpenseService service;
    private final Repository<Category> categories;
    private final AtomicLong nextId;

    public ExpenseController(Repository<Expense> expenses, ExpenseService service, Repository<Category> categories) {
        this.expenses = expenses;
        this.service = service;
        this.categories = categories;
        nextId = new AtomicLong(expenses.findAll().stream().mapToLong(Expense::id).max().orElse(0) + 1);
    }

    @Override public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = (Long) request.getSession(false).getAttribute(AuthFilter.USER_ID_ATTRIBUTE);
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            try {
                BigDecimal amount = new BigDecimal(request.getParameter("amount"));
                String description = request.getParameter("description");
                Category category = categories.findAll().stream().filter(item -> item.userId() == userId)
                        .findFirst().orElseThrow(() -> new IllegalArgumentException("Default category was not found"));
                Expense expense = Expense.builder().id(nextId.getAndIncrement()).userId(userId).walletId(userId)
                        .money(new Money(amount, Currency.getInstance("UAH"))).date(LocalDate.now())
                        .category(category)
                        .description(description).build();
                service.add(expense);
                response.sendRedirect(request.getContextPath() + "/dashboard");
            } catch (IllegalArgumentException exception) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
            }
            return;
        }
        response.setContentType("text/html;charset=UTF-8");
        List<Expense> ownExpenses = expenses.findAll().stream().filter(item -> item.userId() == userId).toList();
        response.getWriter().write("<h1>Журнал витрат</h1><form method='post'><input name='amount' type='number' step='0.01' required>"
                + "<input name='description'><button>Додати витрату</button></form><ul>"
                + ownExpenses.stream().map(item -> "<li>" + item.money().amount().toPlainString() + " UAH — "
                        + escape(item.description() == null ? "Без опису" : item.description()) + "</li>").collect(java.util.stream.Collectors.joining())
                + "</ul><a href='/reports'>Звіти</a> <a href='/logout'>Вийти</a>");
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
