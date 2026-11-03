package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public final class ExpenseController implements WebController {
    @Override public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write("<h1>Журнал витрат</h1><p>Список витрат користувача</p><a href='/logout'>Вийти</a>");
    }
}
