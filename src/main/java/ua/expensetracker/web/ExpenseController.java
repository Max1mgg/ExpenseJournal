package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.DateTimeException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import ua.expensetracker.exception.ValidationException;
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
            String action = value(request, "action", "add");
            try {
                switch (action) {
                    case "deposit" -> {
                        service.walletService().deposit(userId, parseAmount(request));
                        redirect(request, response, "Гаманець поповнено");
                    }
                    case "add" -> {
                        service.addForUser(userId, parseAmount(request), parseDate(request),
                                parseId(request, "category"), request.getParameter("description"));
                        redirect(request, response, "Витрату додано");
                    }
                    case "delete" -> {
                        long id = parseId(request, "expenseId");
                        if (!service.removeForUser(userId, id)) throw new ValidationException("Запис не знайдено");
                        redirect(request, response, "Запис видалено");
                    }
                    case "deleteSelected" -> {
                        String[] values = request.getParameterValues("expenseIds");
                        if (values == null || values.length == 0) {
                            throw new ValidationException("Оберіть хоча б одну витрату");
                        }
                        var ids = Arrays.stream(values).map(value -> parseId(value, "витрати")).toList();
                        int count = service.removeManyForUser(userId, ids);
                        if (count == 0) throw new ValidationException("Записи не знайдено");
                        redirect(request, response, "Видалено витрат: " + count);
                    }
                    case "repeat" -> {
                        service.repeatForUser(userId, parseId(request, "expenseId"));
                        redirect(request, response, "Витрату повторено");
                    }
                    case "edit" -> {
                        service.updateForUser(userId, parseId(request, "expenseId"),
                                parseAmount(request), parseDate(request), parseId(request, "category"), request.getParameter("description"));
                        redirect(request, response, "Зміни збережено");
                    }
                    case "budget" -> {
                        String goal = request.getParameter("budget");
                        if (goal == null || goal.isBlank()) request.getSession().removeAttribute("monthlyGoal");
                        else {
                            BigDecimal amount = new BigDecimal(goal);
                            if (amount.signum() <= 0) throw new ValidationException("Орієнтир має бути більшим за нуль");
                            request.getSession().setAttribute("monthlyGoal", amount);
                        }
                        redirect(request, response, "Орієнтир збережено");
                    }
                    default -> throw new ValidationException("Невідома дія");
                }
            } catch (RuntimeException exception) {
                String message = exception instanceof ValidationException ? exception.getMessage() : "Перевірте введені дані";
                if (!"add".equals(action)) {
                    request.getSession().setAttribute("flashError", message);
                    response.sendRedirect(request.getContextPath() + "/dashboard");
                    return;
                }
                new DashboardRenderer(service).render(request, response, userId,
                        message, null);
            }
            return;
        }
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            Object flash = request.getSession(false).getAttribute("flashMessage");
            request.getSession(false).removeAttribute("flashMessage");
            Object flashError = request.getSession(false).getAttribute("flashError");
            request.getSession(false).removeAttribute("flashError");
            new DashboardRenderer(service).render(request, response, userId, null,
                    flashError == null ? (flash == null ? null : flash.toString()) : flashError.toString(), flashError != null);
            return;
        }
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }

    private static String value(HttpServletRequest request, String name, String fallback) {
        String value = request.getParameter(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private void redirect(HttpServletRequest request, HttpServletResponse response, String message) throws IOException {
        request.getSession().setAttribute("flashMessage", message);
        response.sendRedirect(request.getContextPath() + "/dashboard");
    }

    private static String requiredParam(HttpServletRequest request, String name, String label) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) throw new ValidationException("Вкажіть " + label);
        return value;
    }

    private static BigDecimal parseAmount(HttpServletRequest request) {
        try {
            BigDecimal amount = new BigDecimal(requiredParam(request, "amount", "суму"));
            if (amount.compareTo(new BigDecimal("1000000000")) > 0)
                throw new ValidationException("Сума не може перевищувати 1 000 000 000");
            return amount;
        } catch (NumberFormatException exception) { throw new ValidationException("Вкажіть коректну суму"); }
    }

    private static LocalDate parseDate(HttpServletRequest request) {
        try { return LocalDate.parse(requiredParam(request, "date", "дату")); }
        catch (DateTimeException exception) { throw new ValidationException("Дата має бути коректною та не в майбутньому"); }
    }

    private static long parseId(HttpServletRequest request, String name) { return parseId(requiredParam(request, name, name.equals("category") ? "категорію" : "запис"), name); }
    private static long parseId(String value, String name) {
        try { return Long.parseLong(value); }
        catch (NumberFormatException exception) { throw new ValidationException("Оберіть коректний " + (name.equals("category") ? "категорію" : "запис")); }
    }

}
