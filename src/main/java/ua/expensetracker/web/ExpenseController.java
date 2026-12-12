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

/** Обробляє запити дашборду для створення, зміни, видалення та перегляду витрат. */
public final class ExpenseController implements WebController {
    private final ExpenseService service;

    /** Створює контролер для операцій із витратами через сервіс. */
    public ExpenseController(ExpenseService service) {
        this.service = java.util.Objects.requireNonNull(service);
    }

    /** Обробляє POST-дії та рендерить дашборд для GET-запитів. */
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
                    case "withdraw" -> {
                        service.walletService().withdrawFromPrimary(userId, parseAmount(request));
                        redirect(request, response, "Кошти знято з гаманця");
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

    /** Повертає значення параметра або задане типове значення. */
    private static String value(HttpServletRequest request, String name, String fallback) {
        String value = request.getParameter(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    /** Зберігає повідомлення операції та перенаправляє користувача на дашборд. */
    private void redirect(HttpServletRequest request, HttpServletResponse response, String message) throws IOException {
        request.getSession().setAttribute("flashMessage", message);
        response.sendRedirect(request.getContextPath() + "/dashboard");
    }

    /** Повертає обов’язковий параметр або повідомляє про його відсутність. */
    private static String requiredParam(HttpServletRequest request, String name, String label) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) throw new ValidationException("Вкажіть " + label);
        return value;
    }

    /** Розбирає обов’язкову суму та перетворює помилкове введення на помилку перевірки. */
    private static BigDecimal parseAmount(HttpServletRequest request) {
        try {
            BigDecimal amount = new BigDecimal(requiredParam(request, "amount", "суму"));
            if (amount.compareTo(new BigDecimal("1000000000")) > 0)
                throw new ValidationException("Сума не може перевищувати 1 000 000 000");
            return amount;
        } catch (NumberFormatException exception) { throw new ValidationException("Вкажіть коректну суму"); }
    }

    /** Розбирає дату витрати та повідомляє про неправильний формат. */
    private static LocalDate parseDate(HttpServletRequest request) {
        try { return LocalDate.parse(requiredParam(request, "date", "дату")); }
        catch (DateTimeException exception) { throw new ValidationException("Дата має бути коректною та не в майбутньому"); }
    }

    /** Розбирає ідентифікатор обов’язкового параметра запиту. */
    private static long parseId(HttpServletRequest request, String name) { return parseId(requiredParam(request, name, name.equals("category") ? "категорію" : "запис"), name); }
    /** Перетворює рядок на ідентифікатор або повертає помилку перевірки. */
    private static long parseId(String value, String name) {
        try { return Long.parseLong(value); }
        catch (NumberFormatException exception) { throw new ValidationException("Оберіть коректний " + (name.equals("category") ? "категорію" : "запис")); }
    }

}
