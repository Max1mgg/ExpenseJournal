package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import ua.expensetracker.service.UserService;

/** Обробляє вхід користувача та відображає форму автентифікації. */
public final class LoginController implements WebController {
    private final UserService users;
    /** Створює контролер входу для сервісу користувачів. */
    public LoginController(UserService users) { this.users = Objects.requireNonNull(users); }

    /** Відображає форму входу або автентифікує користувача за POST-запитом. */
    @Override public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            var session = request.getSession(false);
            if (session != null && session.getAttribute(AuthFilter.USER_ID_ATTRIBUTE) != null) {
                response.sendRedirect(request.getContextPath() + "/dashboard");
                return;
            }
        }
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            java.util.Optional<ua.expensetracker.model.User> user;
            try {
                user = users.authenticate(request.getParameter("username"), request.getParameter("password"), request.getRemoteAddr());
            } catch (ua.expensetracker.service.TooManyLoginAttemptsException limited) {
                response.setStatus(429);
                AuthPageRenderer.render(response, request.getContextPath(), false, "Забагато невдалих спроб. Спробуйте через 15 хвилин.");
                return;
            }
            if (user.isEmpty()) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                AuthPageRenderer.render(response, request.getContextPath(), false, "Неправильне ім’я користувача або пароль.");
                return;
            }
            var previousSession = request.getSession(false);
            if (previousSession != null) previousSession.invalidate();
            request.getSession(true).setAttribute(AuthFilter.USER_ID_ATTRIBUTE, user.get().id());
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }
        String registered = "1".equals(request.getParameter("registered")) ? "Акаунт створено, увійдіть" : null;
        AuthPageRenderer.render(response, request.getContextPath(), false, null, registered);
    }
}
