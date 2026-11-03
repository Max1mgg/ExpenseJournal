package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import ua.expensetracker.service.UserService;

public final class LoginController implements WebController {
    private final UserService users;
    public LoginController(UserService users) { this.users = Objects.requireNonNull(users); }

    @Override public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            var user = users.authenticate(request.getParameter("username"), request.getParameter("password"));
            if (user.isEmpty()) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Неправильний логін або пароль");
                return;
            }
            var previousSession = request.getSession(false);
            if (previousSession != null) previousSession.invalidate();
            request.getSession(true).setAttribute(AuthFilter.USER_ID_ATTRIBUTE, user.get().id());
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write("<h1>Журнал витрат</h1><h2>Вхід</h2><form method='post'><input name='username' required>"
                + "<input name='password' type='password' required><button>Увійти</button></form>"
                + "<a href='/register'>Створити обліковий запис</a>");
    }
}
