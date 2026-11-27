package ua.expensetracker.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.User;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.memory.InMemoryRepository;
import ua.expensetracker.service.RegistrationService;
import ua.expensetracker.service.UserService;
import ua.expensetracker.util.PasswordHasher;

class RegistrationControllerTest {
    @Test
    void rendersRegistrationFormForGetRequest() throws Exception {
        StringWriter body = new StringWriter();
        AtomicReference<String> contentType = new AtomicReference<>();
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("setContentType")) contentType.set((String) args[0]);
            if (method.equals("getWriter")) return new PrintWriter(body);
            return null;
        });

        controller().handle(request("GET", null), response);

        assertThat(contentType).hasValue("text/html;charset=UTF-8");
        assertThat(body.toString()).contains("Створити обліковий запис", "name='username'", "name='password'");
    }

    @Test
    void showsValidationErrorForInvalidRegistration() throws Exception {
        StringWriter body = new StringWriter();
        AtomicInteger status = new AtomicInteger();
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("getWriter")) return new PrintWriter(body);
            if (method.equals("setStatus")) status.set((int) args[0]);
            return null;
        });
        HttpServletRequest request = request("POST", "short");

        controller().handle(request, response);

        assertThat(status).hasValue(HttpServletResponse.SC_BAD_REQUEST);
        assertThat(body.toString()).contains("Пароль має містити щонайменше 8 символів");
    }

    @Test
    void registersValidAccountAndRedirectsToLogin() throws Exception {
        AtomicReference<String> redirect = new AtomicReference<>();
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("sendRedirect")) redirect.set((String) args[0]);
            return null;
        });

        controller().handle(request("POST", "password123"), response);

        assertThat(redirect).hasValue("/app/login");
    }

    @Test
    void rejectsInvalidLoginAndRendersLoginForm() throws Exception {
        AtomicInteger errorStatus = new AtomicInteger();
        HttpServletResponse errorResponse = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("sendError")) errorStatus.set((int) args[0]);
            return null;
        });
        LoginController login = new LoginController(new UserService(
                new InMemoryRepository<User>(), new PasswordHasher()));

        login.handle(request("POST", "password123"), errorResponse);

        assertThat(errorStatus).hasValue(HttpServletResponse.SC_UNAUTHORIZED);
        StringWriter body = new StringWriter();
        HttpServletResponse pageResponse = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("getWriter")) return new PrintWriter(body);
            return null;
        });
        login.handle(request("GET", null), pageResponse);
        assertThat(body.toString()).contains("<h2>Вхід</h2>", "name='username'");
    }

    private RegistrationController controller() {
        var users = new InMemoryRepository<User>();
        var wallets = new InMemoryRepository<Wallet>();
        var categories = new InMemoryRepository<Category>();
        var userService = new UserService(users, new PasswordHasher());
        return new RegistrationController(new RegistrationService(userService, wallets, categories));
    }

    private HttpServletRequest request(String method, String password) {
        return proxy(HttpServletRequest.class, (name, args) -> switch (name) {
            case "getMethod" -> method;
            case "getParameter" -> "password".equals(args[0]) ? password : "demo_user";
            case "getContextPath" -> "/app";
            default -> null;
        });
    }

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (instance, method, args) -> invocation.call(method.getName(), args));
    }

    @FunctionalInterface
    private interface Invocation {
        Object call(String method, Object[] args) throws Throwable;
    }
}
