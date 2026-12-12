package ua.expensetracker.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

/** Перевіряє перенаправлення, маршрутизацію та обробку помилок диспетчера. */
class DispatcherServletTest {
    /** Перевіряє перенаправлення кореневого шляху до дашборду для автентифікованого користувача. */
    @Test
    void redirectsRootToDashboardWhenAuthenticated() throws Exception {
        AtomicReference<String> redirect = new AtomicReference<>();
        HttpSession session = proxy(HttpSession.class, (method, args) ->
                method.equals("getAttribute") && args[0].equals(AuthFilter.USER_ID_ATTRIBUTE) ? 4L : null);
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("sendRedirect")) redirect.set((String) args[0]);
            return null;
        });

        servlet(Map.of()).service(request("/", session), response);

        assertThat(redirect).hasValue("/app/dashboard");
    }

    /** Перевіряє перенаправлення кореневого шляху на вхід без активної сесії. */
    @Test
    void redirectsRootToLoginWithoutSession() throws Exception {
        AtomicReference<String> redirect = new AtomicReference<>();
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("sendRedirect")) redirect.set((String) args[0]);
            return null;
        });

        servlet(Map.of()).service(request("/", null), response);

        assertThat(redirect).hasValue("/app/login");
    }

    /** Перевіряє статус 404 для невідомого маршруту. */
    @Test
    void returnsNotFoundForUnknownRoute() throws Exception {
        AtomicInteger status = new AtomicInteger();
        HttpServletResponse response = response(status, false);

        servlet(Map.of()).service(request("/missing"), response);

        assertThat(status).hasValue(HttpServletResponse.SC_NOT_FOUND);
    }

    /** Перевіряє нормалізацію URL із параметром сесії та передавання запиту контролеру. */
    @Test
    void routesDashboardWithUrlSessionParameter() throws Exception {
        AtomicInteger handled = new AtomicInteger();
        WebController dashboard = (request, response) -> handled.incrementAndGet();
        servlet(Map.of("/dashboard", dashboard)).service(request("/dashboard;jsessionid=abc"), response(new AtomicInteger(), false));
        assertThat(handled).hasValue(1);
    }

    /** Перевіряє перетворення помилки введення-виведення контролера на статус 500. */
    @Test
    void convertsControllerIoFailureToServerError() throws Exception {
        WebController broken = (request, response) -> { throw new IOException("test failure"); };
        AtomicInteger status = new AtomicInteger();

        servlet(Map.of("/broken", broken)).service(request("/broken"), response(status, false));

        assertThat(status).hasValue(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    /** Переконується, що після фіксації відповіді диспетчер не надсилає другу помилку. */
    @Test
    void avoidsWritingAnotherErrorAfterResponseWasCommitted() throws Exception {
        WebController broken = (request, response) -> { throw new IOException("test failure"); };
        AtomicInteger status = new AtomicInteger();

        servlet(Map.of("/broken", broken)).service(request("/broken"), response(status, true));

        assertThat(status).hasValue(0);
    }

    /** Перевіряє журналювання, якщо відповідь про помилку не вдалося надіслати. */
    @Test
    void logsWhenErrorResponseCannotBeWritten() throws Exception {
        AtomicInteger attempts = new AtomicInteger();
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("isCommitted")) return false;
            if (method.equals("sendError")) {
                attempts.incrementAndGet();
                throw new IOException("response disconnected");
            }
            return null;
        });

        servlet(Map.of()).service(request("/missing"), response);

        assertThat(attempts).hasValue(2);
    }

    /** Створює диспетчер із однаковим набором маршрутів для тестових запитів. */
    private DispatcherServlet servlet(Map<String, WebController> routes) {
        return new DispatcherServlet(routes, routes);
    }

    /** Створює проксі GET-запиту до вказаного шляху без сесії. */
    private HttpServletRequest request(String path) {
        return request(path, null);
    }

    /** Створює проксі GET-запиту з указаною сесією. */
    private HttpServletRequest request(String path, HttpSession session) {
        return proxy(HttpServletRequest.class, (method, args) -> switch (method) {
            case "getMethod" -> "GET";
            case "getRequestURI" -> "/app" + path;
            case "getContextPath" -> "/app";
            case "getSession" -> session;
            default -> null;
        });
    }

    /** Створює проксі відповіді з керованими статусом і станом фіксації. */
    private HttpServletResponse response(AtomicInteger status, boolean committed) {
        return proxy(HttpServletResponse.class, (method, args) -> switch (method) {
            case "isCommitted" -> committed;
            case "sendError" -> { status.set((int) args[0]); yield null; }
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
