package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;
import ua.expensetracker.service.DateRange;
import ua.expensetracker.service.ExpenseService;
import ua.expensetracker.service.PeriodSelection;
import ua.expensetracker.util.CsvSanitizer;

/** Експортує витрати автентифікованого користувача у UTF-8 CSV. */
public final class ExpenseExportController implements WebController {
    private final ExpenseService expenses;

    /** Створює контролер експорту для сервісу витрат. */
    public ExpenseExportController(ExpenseService expenses) {
        this.expenses = Objects.requireNonNull(expenses);
    }

    /** Формує CSV-відповідь із витратами, що відповідають вибраному періоду. */
    @Override public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = (Long) request.getSession(false).getAttribute(AuthFilter.USER_ID_ATTRIBUTE);
        PeriodSelection selection = PeriodSelection.parse(request.getParameter("period") == null
                ? "all" : request.getParameter("period"), request.getParameter("offset"));
        DateRange range = selection.range(LocalDate.now());
        String rows = expenses.findForUser(userId).stream()
                .filter(expense -> range == null || range.contains(expense.date()))
                .map(ExpenseExportController::row)
                .collect(Collectors.joining("\r\n"));
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=expenses.csv");
        response.getWriter().write("\uFEFFdate,amount,currency,category,description\r\n" + rows + "\r\n");
    }

    /** Перетворює витрату на CSV-рядок із безпечними текстовими полями. */
    private static String row(Expense expense) {
        return String.join(",", quote(expense.date().toString()), quote(expense.money().amount().toPlainString()),
                quote(expense.money().currency().getCurrencyCode()), quote(CsvSanitizer.sanitize(expense.category().name())),
                quote(CsvSanitizer.sanitize(expense.description() == null ? "" : expense.description())));
    }

    /** Обрамляє значення лапками та подвоює наявні лапки для CSV. */
    private static String quote(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
