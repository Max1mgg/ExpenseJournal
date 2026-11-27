package ua.expensetracker.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class DispatcherServletTest {
    @Test
    void returnsNotFoundForUnknownRoute() throws Exception {
        AtomicInteger status = new AtomicInteger();
        HttpServletResponse response = response(status, false);

        servlet(Map.of()).service(request("/missing"), response);

        assertThat(status).hasValue(HttpServletResponse.SC_NOT_FOUND);
    }

    @Test
    void convertsControllerIoFailureToServerError() throws Exception {
        WebController broken = (request, response) -> { throw new IOException("test failure"); };
        AtomicInteger status = new AtomicInteger();

        servlet(Map.of("/broken", broken)).service(request("/broken"), response(status, false));

        assertThat(status).hasValue(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    void avoidsWritingAnotherErrorAfterResponseWasCommitted() throws Exception {
        WebController broken = (request, response) -> { throw new IOException("test failure"); };
        AtomicInteger status = new AtomicInteger();

        servlet(Map.of("/broken", broken)).service(request("/broken"), response(status, true));

        assertThat(status).hasValue(0);
    }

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

    private DispatcherServlet servlet(Map<String, WebController> routes) {
        return new DispatcherServlet(routes, routes);
    }

    private HttpServletRequest request(String path) {
        return proxy(HttpServletRequest.class, (method, args) -> switch (method) {
            case "getMethod" -> "GET";
            case "getRequestURI" -> "/app" + path;
            case "getContextPath" -> "/app";
            default -> null;
        });
    }

    private HttpServletResponse response(AtomicInteger status, boolean committed) {
        return proxy(HttpServletResponse.class, (method, args) -> switch (method) {
            case "isCommitted" -> committed;
            case "sendError" -> { status.set((int) args[0]); yield null; }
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
