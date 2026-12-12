package ua.expensetracker.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Налаштовує кодування й заголовки безпеки та перевіряє автентифікацію і CSRF-захист запитів. */
public final class AuthFilter implements Filter {
    public static final String USER_ID_ATTRIBUTE = "userId";
    public static final String CSRF_ATTRIBUTE = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    /** Перевіряє запит, створює CSRF-токен за потреби та передає його далі. */
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request.getCharacterEncoding() == null) request.setCharacterEncoding("UTF-8");
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        HttpSession session = httpRequest.getSession(false);
        String requestUri = httpRequest.getRequestURI();
        String contextPath = httpRequest.getContextPath() == null ? "" : httpRequest.getContextPath();
        String path = requestUri == null ? "/" : requestUri.substring(contextPath.length());
        int matrix = path.indexOf(';');
        if (matrix >= 0) path = path.substring(0, matrix);
        if (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);
        httpResponse.setHeader("X-Content-Type-Options", "nosniff");
        httpResponse.setHeader("X-Frame-Options", "DENY");
        httpResponse.setHeader("Referrer-Policy", "same-origin");
        httpResponse.setHeader("Content-Security-Policy", "default-src 'self'; img-src 'self' data:; frame-ancestors 'none'");
        if (path.startsWith("/dashboard") || path.startsWith("/reports") || path.startsWith("/export"))
            httpResponse.setHeader("Cache-Control", "no-store");
        if ("POST".equalsIgnoreCase(httpRequest.getMethod()) && !path.equals("/login") && !path.equals("/register")) {
            if (session == null) {
                httpResponse.sendRedirect(httpRequest.getContextPath() + "/login");
                return;
            }
            Object expected = session == null ? null : session.getAttribute(CSRF_ATTRIBUTE);
            String supplied = httpRequest.getParameter("_csrf");
            if (!(expected instanceof String token) || supplied == null ||
                    !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8))) {
                httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        }
        if ((path.equals("/") || path.equals("/dashboard") || path.equals("/reports") || path.equals("/export") || path.equals("/logout")) &&
                (session == null || session.getAttribute(USER_ID_ATTRIBUTE) == null)) {
            httpResponse.sendRedirect(httpRequest.getContextPath() + "/login");
            return;
        }
        if (session != null && session.getAttribute(CSRF_ATTRIBUTE) == null) {
            byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes);
            session.setAttribute(CSRF_ATTRIBUTE, Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
        }
        chain.doFilter(request, response);
    }
}
