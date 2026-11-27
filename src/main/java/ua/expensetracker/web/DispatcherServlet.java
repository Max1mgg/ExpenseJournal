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

/** One HTTP entry point that routes requests to simple controller objects. */
public final class DispatcherServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LoggerFactory.getLogger(DispatcherServlet.class);
    private final transient Map<String, WebController> getRoutes;
    private final transient Map<String, WebController> postRoutes;

    public DispatcherServlet(Map<String, WebController> getRoutes, Map<String, WebController> postRoutes) {
        this.getRoutes = Map.copyOf(Objects.requireNonNull(getRoutes));
        this.postRoutes = Map.copyOf(Objects.requireNonNull(postRoutes));
    }

    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) {
        dispatch(getRoutes, request, response);
    }

    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        dispatch(postRoutes, request, response);
    }

    private void dispatch(Map<String, WebController> routes, HttpServletRequest request,
                          HttpServletResponse response) {
        try {
            route(routes, request, response);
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

    private void route(Map<String, WebController> routes, HttpServletRequest request,
                       HttpServletResponse response) throws ServletException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        WebController controller = routes.get(path);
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
