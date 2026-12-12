package ua.expensetracker.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Єдина точка входу HTTP-запитів, яка передає їх відповідним контролерам. */
public final class DispatcherServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LoggerFactory.getLogger(DispatcherServlet.class);
    private final transient Map<String, WebController> getRoutes;
    private final transient Map<String, WebController> postRoutes;

    /** Створює диспетчер із маршрутами для GET- і POST-запитів. */
    public DispatcherServlet(Map<String, WebController> getRoutes, Map<String, WebController> postRoutes) {
        this.getRoutes = Map.copyOf(Objects.requireNonNull(getRoutes));
        this.postRoutes = Map.copyOf(Objects.requireNonNull(postRoutes));
    }

    /** Передає GET-запит диспетчеру маршрутів читання. */
    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) {
        dispatch(getRoutes, request, response);
    }

    /** Передає POST-запит диспетчеру маршрутів зміни даних. */
    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        dispatch(postRoutes, request, response);
    }

    /** Виконує маршрутизацію та перетворює помилки контролерів на HTTP-відповіді. */
    private void dispatch(Map<String, WebController> routes, HttpServletRequest request,
                          HttpServletResponse response) {
        try {
            route(routes, request, response);
        } catch (RuntimeException exception) {
            LOGGER.error("Unexpected request failure", exception);
            if (response.isCommitted()) return;
            try {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.setContentType("text/html;charset=UTF-8");
                response.getWriter().write("<!doctype html><html lang='uk'><meta charset='UTF-8'><title>Помилка</title><p>Сталася внутрішня помилка.</p>");
            } catch (IOException writeFailure) {
                exception.addSuppressed(writeFailure);
                LOGGER.error("Could not write generic error response", exception);
            }
        } catch (ServletException exception) {
            LOGGER.error("Servlet request failed", exception);
            if (response.isCommitted()) return;
            try {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            } catch (IOException sendErrorFailure) {
                exception.addSuppressed(sendErrorFailure);
                LOGGER.error("Could not send servlet error response", exception);
            }
        }
    }

    /** Нормалізує шлях, знаходить контролер і передає йому запит. */
    private void route(Map<String, WebController> routes, HttpServletRequest request,
                       HttpServletResponse response) throws ServletException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        int matrixParameter = path.indexOf(';');
        if (matrixParameter >= 0) path = path.substring(0, matrixParameter);
        if (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);
        if ("/".equals(path) && "GET".equalsIgnoreCase(request.getMethod())) {
            try {
                var session = request.getSession(false);
                boolean authenticated = session != null && session.getAttribute(AuthFilter.USER_ID_ATTRIBUTE) != null;
                response.sendRedirect(request.getContextPath() + (authenticated ? "/dashboard" : "/login"));
            } catch (IOException exception) {
                throw new ServletException("Could not redirect root request", exception);
            }
            return;
        }
        WebController controller = routes.get(path);
        if (controller == null) {
            String requestedPath = path;
            controller = routes.entrySet().stream().filter(entry -> entry.getKey().endsWith("/*"))
                    .filter(entry -> requestedPath.startsWith(entry.getKey().substring(0, entry.getKey().length() - 1)))
                    .map(Map.Entry::getValue).findFirst().orElse(null);
        }
        if (controller == null) {
            try {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } catch (IOException exception) {
                throw new ServletException("Could not send not-found response", exception);
            }
            return;
        }
        try {
            controller.handle(request, response);
        } catch (IOException | ServletException exception) {
            LOGGER.error("Could not handle request for {}", path, exception);
            if (response.isCommitted()) throw new ServletException("Request handling failed", exception);
            try {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            } catch (IOException sendErrorFailure) {
                exception.addSuppressed(sendErrorFailure);
                throw new ServletException("Could not send request error", exception);
            }
        }
    }
}
