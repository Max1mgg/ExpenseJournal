package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Currency;
import java.util.Locale;
import ua.expensetracker.service.RegistrationService;

/** Обробляє реєстрацію користувача та відображає форму створення облікового запису. */
public final class RegistrationController implements WebController {
    private final RegistrationService registrations;

    /** Створює контролер із сервісом реєстрації. */
    public RegistrationController(RegistrationService registrations) {
        this.registrations = java.util.Objects.requireNonNull(registrations);
    }

    /** Показує форму реєстрації або створює обліковий запис за POST-запитом. */
    @Override
    public synchronized void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            var session = request.getSession(false);
            if (session != null && session.getAttribute(AuthFilter.USER_ID_ATTRIBUTE) != null) {
                response.sendRedirect(request.getContextPath() + "/dashboard");
                return;
            }
            renderForm(request, response, null);
            return;
        }

        try {
            String password = request.getParameter("password");
            if (password == null || !password.equals(request.getParameter("passwordRepeat")))
                throw new IllegalArgumentException("Passwords do not match");
            registrations.register(request.getParameter("username"), password,
                    Currency.getInstance("UAH"), Locale.forLanguageTag("uk-UA"));
            response.sendRedirect(request.getContextPath() + "/login?registered=1");
        } catch (IllegalArgumentException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            renderForm(request, response, translateError(exception.getMessage()));
        }
    }

    /** Рендерить форму реєстрації з повідомленням про помилку за потреби. */
    private static void renderForm(HttpServletRequest request, HttpServletResponse response, String error) throws IOException {
        AuthPageRenderer.render(response, request.getContextPath(), true, error);
    }

    /** Перекладає відомі помилки реєстрації на зрозумілі користувачу повідомлення. */
    private static String translateError(String message) {
        return switch (message) {
            case "Username must be 3-30 letters, digits, or underscores" ->
                    "Ім’я користувача має містити 3–30 латинських літер, цифр або знаків _";
            case "Username is already taken" -> "Це ім’я користувача вже зайняте";
            case "Password must contain at least 8 characters" -> "Пароль має містити щонайменше 8 символів";
            case "Passwords do not match" -> "Паролі не збігаються";
            default -> "Не вдалося створити обліковий запис. Перевір введені дані";
        };
    }
}
