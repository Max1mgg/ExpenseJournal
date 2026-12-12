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

/** Перевіряє HTTP-відповіді контролерів реєстрації та входу. */
class RegistrationControllerTest {
    /** Перевіряє успішне відображення форми реєстрації для GET-запиту. */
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
        assertThat(body.toString()).contains("Створити обліковий запис", "name='username'", "name='password'", "name='passwordRepeat'");
    }

    /** Перевіряє повідомлення валідації для некоректного пароля під час реєстрації. */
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

    /** Перевіряє відхилення реєстрації, якщо повторений пароль не збігається. */
    @Test
    void rejectsRegistrationWhenRepeatedPasswordDoesNotMatch() throws Exception {
        StringWriter body = new StringWriter();
        AtomicInteger status = new AtomicInteger();
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("getWriter")) return new PrintWriter(body);
            if (method.equals("setStatus")) status.set((int) args[0]);
            return null;
        });
        controller().handle(request("POST", "password123", "different123"), response);
        assertThat(status).hasValue(HttpServletResponse.SC_BAD_REQUEST);
        assertThat(body.toString()).contains("Паролі не збігаються");
    }

    /** Перевіряє створення облікового запису й перенаправлення на сторінку входу. */
    @Test
    void registersValidAccountAndRedirectsToLogin() throws Exception {
        AtomicReference<String> redirect = new AtomicReference<>();
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("sendRedirect")) redirect.set((String) args[0]);
            return null;
        });

        controller().handle(request("POST", "password123"), response);

        assertThat(redirect).hasValue("/app/login?registered=1");
    }

    /** Перевіряє використання типографічного апострофа в повідомленні про зайняте ім’я. */
    @Test
    void usesTheSameTypographicApostropheInUsernameErrors() throws Exception {
        RegistrationController controller = controller();
        controller.handle(request("POST", "password123"), proxy(HttpServletResponse.class, (method, args) -> null));
        StringWriter body = new StringWriter();
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("getWriter")) return new PrintWriter(body);
            return null;
        });

        controller.handle(request("POST", "password123"), response);

        assertThat(body.toString()).contains("Це ім’я користувача вже зайняте").doesNotContain("Це ім'я користувача");
    }

    /** Перевіряє помилку входу для невірного пароля та відображення форми автентифікації. */
    @Test
    void rejectsInvalidLoginAndRendersLoginForm() throws Exception {
        AtomicInteger errorStatus = new AtomicInteger();
        StringWriter body = new StringWriter();
        HttpServletResponse errorResponse = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("setStatus")) errorStatus.set((int) args[0]);
            if (method.equals("getWriter")) return new PrintWriter(body);
            return null;
        });
        LoginController login = new LoginController(new UserService(
                new InMemoryRepository<User>(), new PasswordHasher()));
        login.handle(request("POST", "password123"), errorResponse);
        assertThat(errorStatus).hasValue(HttpServletResponse.SC_UNAUTHORIZED);
        assertThat(body.toString()).contains("Вітаємо знову", "name='username'",
                "Неправильне ім’я користувача або пароль");
    }

    /** Створює контролер реєстрації з репозиторіями в пам’яті. */
    private RegistrationController controller() {
        var users = new InMemoryRepository<User>();
        var wallets = new InMemoryRepository<Wallet>();
        var categories = new InMemoryRepository<Category>();
        var userService = new UserService(users, new PasswordHasher());
        return new RegistrationController(new RegistrationService(userService, wallets, categories));
    }

    /** Створює проксі запиту з однаковими значеннями обох полів пароля. */
    private HttpServletRequest request(String method, String password) {
        return request(method, password, password);
    }

    /** Створює проксі запиту з указаними значеннями пароля та його повтору. */
    private HttpServletRequest request(String method, String password, String repeated) {
        return proxy(HttpServletRequest.class, (name, args) -> switch (name) {
            case "getMethod" -> method;
            case "getParameter" -> "password".equals(args[0]) ? password
                    : "passwordRepeat".equals(args[0]) ? repeated : "demo_user";
            case "getContextPath" -> "/app";
            default -> null;
        });
    }

    /** Створює типізований динамічний проксі для тестового інтерфейсу. */
    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (instance, method, args) -> invocation.call(method.getName(), args));
    }

    /** Визначає дію, яку виконує обробник методу тестового проксі. */
    @FunctionalInterface
    private interface Invocation {
        /** Обробляє виклик методу проксі за його назвою та аргументами. */
        Object call(String method, Object[] args) throws Throwable;
    }
}
