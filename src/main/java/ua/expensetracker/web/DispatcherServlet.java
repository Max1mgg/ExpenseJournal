package ua.expensetracker.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;

/** One HTTP entry point that routes requests to simple controller objects. */
public final class DispatcherServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final transient Map<String, WebController> getRoutes;
    private final transient Map<String, WebController> postRoutes;

    public DispatcherServlet(Map<String, WebController> getRoutes, Map<String, WebController> postRoutes) {
        this.getRoutes = Map.copyOf(Objects.requireNonNull(getRoutes));
        this.postRoutes = Map.copyOf(Objects.requireNonNull(postRoutes));
    }

    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        route(getRoutes, request, response);
    }

    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        route(postRoutes, request, response);
    }

    private void route(Map<String, WebController> routes, HttpServletRequest request,
                       HttpServletResponse response) throws IOException, ServletException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        WebController controller = routes.get(path);
        if (controller == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        controller.handle(request, response);
    }
}
