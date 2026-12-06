package ua.expensetracker.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class AuthFilterTest {
    @Test
    void redirectsProtectedPostWithExpiredSessionToLogin() throws Exception {
        AtomicReference<String> redirect = new AtomicReference<>();
        AtomicInteger status = new AtomicInteger();
        HttpServletRequest request = request("POST", "/dashboard", null, null);
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("sendRedirect")) redirect.set((String) args[0]);
            if (method.equals("sendError")) status.set((int) args[0]);
            return null;
        });

        new AuthFilter().doFilter(request, response, chain(new AtomicInteger()));

        assertThat(redirect).hasValue("/app/login");
        assertThat(status).hasValue(0);
    }

    @Test
    void rejectsWrongCsrfTokenWhenSessionStillExists() throws Exception {
        HttpSession session = proxy(HttpSession.class, (method, args) -> {
            if (method.equals("getAttribute") && args[0].equals(AuthFilter.CSRF_ATTRIBUTE)) return "expected";
            if (method.equals("getAttribute") && args[0].equals(AuthFilter.USER_ID_ATTRIBUTE)) return 3L;
            return null;
        });
        AtomicInteger status = new AtomicInteger();
        HttpServletRequest request = request("POST", "/dashboard", session, "wrong");
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("sendError")) status.set((int) args[0]);
            return null;
        });

        new AuthFilter().doFilter(request, response, chain(new AtomicInteger()));

        assertThat(status).hasValue(HttpServletResponse.SC_FORBIDDEN);
    }

    @Test
    void redirectsWhenNoAuthenticatedSession() throws Exception {
        AtomicReference<String> redirect = new AtomicReference<>();
        AtomicInteger proceeded = new AtomicInteger();
        HttpServletRequest request = request(null);
        HttpServletResponse response = proxy(HttpServletResponse.class, (method, args) -> {
            if (method.equals("sendRedirect")) redirect.set((String) args[0]);
            return null;
        });
        new AuthFilter().doFilter(request, response, chain(proceeded));

        assertThat(redirect).hasValue("/app/login");
        assertThat(proceeded).hasValue(0);
    }

    @Test
    void continuesWhenSessionContainsUserId() throws Exception {
        HttpSession session = proxy(HttpSession.class, (method, args) ->
                method.equals("getAttribute") && args[0].equals(AuthFilter.USER_ID_ATTRIBUTE) ? 3L : null);
        AtomicInteger proceeded = new AtomicInteger();
        new AuthFilter().doFilter(request(session), proxy(HttpServletResponse.class, (method, args) -> null), chain(proceeded));
        assertThat(proceeded).hasValue(1);
    }

    private HttpServletRequest request(HttpSession session) {
        return request("GET", "/dashboard", session, null);
    }

    private HttpServletRequest request(String httpMethod, String path, HttpSession session, String csrf) {
        return proxy(HttpServletRequest.class, (method, args) -> switch (method) {
            case "getSession" -> session;
            case "getContextPath" -> "/app";
            case "getRequestURI" -> "/app" + path;
            case "getMethod" -> httpMethod;
            case "getParameter" -> "_csrf".equals(args[0]) ? csrf : null;
            default -> null;
        });
    }

    private FilterChain chain(AtomicInteger calls) {
        return (request, response) -> calls.incrementAndGet();
    }

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (instance, method, args) -> invocation.call(method.getName(), args));
    }

    @FunctionalInterface private interface Invocation {
        Object call(String method, Object[] args) throws Throwable;
    }
}
