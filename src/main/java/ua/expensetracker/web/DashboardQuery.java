package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import ua.expensetracker.service.PeriodSelection;

/** Зберігає параметри дашборду, зчитуючи їх із GET-запиту та використовуючи типові значення для POST. */
record DashboardQuery(PeriodSelection period, String categoryId, String query, int page, int size) {
    /** Створює стан дашборду з параметрів HTTP-запиту. */
    static DashboardQuery from(HttpServletRequest request) {
        if (!"GET".equalsIgnoreCase(request.getMethod()))
            return new DashboardQuery(PeriodSelection.parse("month", "0"), "", "", 1, 20);
        return new DashboardQuery(
                PeriodSelection.parse(request.getParameter("period"), request.getParameter("offset")),
                text(request.getParameter("category")), text(request.getParameter("q")).trim(),
                number(request.getParameter("page"), 1, 1, 100_000), number(request.getParameter("size"), 20, 1, 100));
    }

    /** Формує URL дашборду з вибраним періодом, фільтрами та сторінкою. */
    String href(String context, PeriodSelection target, int pageNumber) {
        StringBuilder url = new StringBuilder(context).append("/dashboard?period=").append(target.key());
        if (target.offset() != 0) url.append("&offset=").append(target.offset());
        if (!categoryId.isBlank()) url.append("&category=").append(enc(categoryId));
        if (!query.isBlank()) url.append("&q=").append(enc(query));
        if (size != 20) url.append("&size=").append(size);
        if (pageNumber > 1) url.append("&page=").append(pageNumber);
        return url.toString();
    }

    /** Повертає порожній рядок замість відсутнього параметра. */
    private static String text(String value) { return value == null ? "" : value; }
    /** Кодує значення параметра URL у UTF-8. */
    private static String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
    /** Розбирає ціле число та обмежує його заданим діапазоном. */
    private static int number(String raw, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(raw))); } catch (RuntimeException e) { return fallback; }
    }
}