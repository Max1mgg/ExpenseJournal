package ua.expensetracker.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@FunctionalInterface
public interface WebController {
    void handle(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException;
}
