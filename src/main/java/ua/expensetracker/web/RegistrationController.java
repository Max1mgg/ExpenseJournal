package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.Repository;
import ua.expensetracker.service.UserService;

public final class RegistrationController implements WebController {
    private final UserService users;
    private final Repository<Wallet> wallets;
    private final Repository<Category> categories;
    private final AtomicLong nextCategoryId;

    public RegistrationController(UserService users, Repository<Wallet> wallets,
                                  Repository<Category> categories) {
        this.users = Objects.requireNonNull(users);
        this.wallets = Objects.requireNonNull(wallets);
        this.categories = Objects.requireNonNull(categories);
        nextCategoryId = new AtomicLong(categories.findAll().stream()
                .mapToLong(Category::id).max().orElse(0) + 1);
    }

    @Override
    public synchronized void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            renderForm(response, null);
            return;
        }

        try {
            var user = users.register(request.getParameter("username"), request.getParameter("password"),
                    Currency.getInstance("UAH"), Locale.forLanguageTag("uk-UA"));
            wallets.save(new Wallet(user.id(), user.id(), "Основний", Currency.getInstance("UAH"),
                    new Money(new BigDecimal("1000.00"), Currency.getInstance("UAH"))));
            categories.save(new Category(nextCategoryId.getAndIncrement(), user.id(), null, "Інше"));
            response.sendRedirect(request.getContextPath() + "/login");
        } catch (IllegalArgumentException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            renderForm(response, translateError(exception.getMessage()));
        }
    }

    private static void renderForm(HttpServletResponse response, String error) throws IOException {
        var writer = response.getWriter();
        writer.write("<!doctype html><html lang='uk'><meta charset='UTF-8'><title>Реєстрація</title><body>");
        writer.write("<h1>Створити обліковий запис</h1>");
        if (error != null) {
            writer.write("<p role='alert' style='color:#b00020'>" + escapeHtml(error) + "</p>");
        }
        writer.write("<p>Ім'я: 3–30 символів, латинські літери, цифри або знак _. Пароль: щонайменше 8 символів.</p>");
        writer.write("<form method='post'><label>Ім'я користувача <input name='username' "
                + "minlength='3' maxlength='30' pattern='[A-Za-z0-9_]+' autocomplete='username' required>"
                + "</label><br>");
        writer.write("<label>Пароль <input name='password' type='password' minlength='8' "
                + "autocomplete='new-password' required>"
                + "</label><br><button type='submit'>Зареєструватися</button></form>");
        writer.write("<p><a href='/login'>Уже маєш обліковий запис? Увійти</a></p></body></html>");
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String translateError(String message) {
        return switch (message) {
            case "Username must be 3-30 letters, digits, or underscores" ->
                    "Ім'я користувача має містити 3–30 латинських літер, цифр або знаків _";
            case "Username is already taken" -> "Це ім'я користувача вже зайняте";
            case "Password must contain at least 8 characters" -> "Пароль має містити щонайменше 8 символів";
            default -> "Не вдалося створити обліковий запис. Перевір введені дані";
        };
    }
}
