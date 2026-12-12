package ua.expensetracker.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Визначає контракт обробника HTTP-запиту. */
@FunctionalInterface
public interface WebController {
    /** Обробляє HTTP-запит і записує відповідь. */
    void handle(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException;
}
