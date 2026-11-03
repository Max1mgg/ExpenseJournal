package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import ua.expensetracker.service.UserService;

public final class RegistrationController implements WebController {
    private final UserService users;
    public RegistrationController(UserService users) { this.users = Objects.requireNonNull(users); }

    @Override public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            response.getWriter().write("<h1>Реєстрація</h1><form method='post'><input name='username' required>"
                    + "<input name='password' type='password' required><button>Зареєструватися</button></form>");
            return;
        }
        try {
            users.register(request.getParameter("username"), request.getParameter("password"),
                    Currency.getInstance("UAH"), Locale.forLanguageTag("uk-UA"));
            response.sendRedirect(request.getContextPath() + "/login");
        } catch (IllegalArgumentException exception) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
        }
    }
}
