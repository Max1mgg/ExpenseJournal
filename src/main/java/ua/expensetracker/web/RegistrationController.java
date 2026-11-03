package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import ua.expensetracker.service.UserService;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.model.Category;
import ua.expensetracker.repository.Repository;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.concurrent.atomic.AtomicLong;

public final class RegistrationController implements WebController {
    private final UserService users;
    private final Repository<Wallet> wallets;
    private final Repository<Category> categories;
    private final AtomicLong nextCategoryId;
    public RegistrationController(UserService users, Repository<Wallet> wallets, Repository<Category> categories) {
        this.users = Objects.requireNonNull(users);
        this.wallets = Objects.requireNonNull(wallets);
        this.categories = Objects.requireNonNull(categories);
        nextCategoryId = new AtomicLong(categories.findAll().stream().mapToLong(Category::id).max().orElse(0) + 1);
    }

    @Override public synchronized void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            response.getWriter().write("<h1>Реєстрація</h1><form method='post'><input name='username' required>"
                    + "<input name='password' type='password' required><button>Зареєструватися</button></form>");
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
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
        }
    }
}
