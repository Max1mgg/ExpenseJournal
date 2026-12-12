package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Currency;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.service.DateRange;
import ua.expensetracker.service.ExpenseAnalytics;
import ua.expensetracker.service.ExpenseService;
import ua.expensetracker.service.PeriodSelection;
import ua.expensetracker.util.LocaleFormat;

/** Формує звітні підсумки витрат за спільною моделлю вибору періоду. */
public final class ReportController implements WebController {
    private static final Locale UK = Locale.forLanguageTag("uk-UA");
    private final ExpenseService expenses;
    private final ExpenseAnalytics analytics;
    private final Clock clock;

    /** Створює контролер звітів із системним джерелом часу. */
    public ReportController(ExpenseService expenses, ExpenseAnalytics analytics) {
        this(expenses, analytics, Clock.systemDefaultZone());
    }

    /** Ініціалізує контролер звітів із сервісами та заданим джерелом часу. */
    ReportController(ExpenseService expenses, ExpenseAnalytics analytics, Clock clock) {
        this.expenses = Objects.requireNonNull(expenses);
        this.analytics = Objects.requireNonNull(analytics);
        this.clock = Objects.requireNonNull(clock);
    }

    /** Фільтрує витрати вибраного періоду та рендерить звіт із підсумками. */
    @Override public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        long userId = (Long) request.getSession(false).getAttribute(AuthFilter.USER_ID_ATTRIBUTE);
        String period = request.getParameter("period");
        String offset = request.getParameter("offset");
        PeriodSelection selection = PeriodSelection.parse(period == null ? "month" : period, offset);
        LocalDate today = LocalDate.now(clock);
        DateRange range = selection.range(today);
        List<Expense> selected = expenses.findForUser(userId).stream()
                .filter(item -> item.status() == ExpenseStatus.CONFIRMED)
                .filter(item -> range == null || range.contains(item.date()))
                .filter(item -> !item.date().isAfter(today))
                .toList();
        var totals = analytics.sumByCategory(selected);
        LocaleFormat format = new LocaleFormat(UK);
        Map<Currency, BigDecimal> amountByCurrency = new HashMap<>();
        Map<Currency, Long> countByCurrency = new HashMap<>();
        selected.forEach(item -> {
            amountByCurrency.merge(item.money().currency(), item.money().amount(), BigDecimal::add);
            countByCurrency.merge(item.money().currency(), 1L, Long::sum);
        });
        String rows = totals.stream().map(total -> {
            String amount = format.formatAmount(total.amount(), total.currency().getDefaultFractionDigits()) + " " + total.currency().getCurrencyCode();
            String percent = total.sharePercent().stripTrailingZeros().toPlainString();
            return "<tr><td data-label='Категорія'>" + esc(total.categoryName()) + "</td><td data-label='Сума' class='report-amount'>"
                    + amount + "</td><td data-label='К-сть'>" + total.count() + "</td><td data-label='Частка' class='share-cell'>"
                    + "<div class='share-bar'><progress class='share-progress' max='100' value='" + total.sharePercent() + "' aria-label='Частка "
                    + percent + "%'></progress><span>" + percent + "%</span></div></td></tr>";
        }).collect(Collectors.joining());
        String foot = amountByCurrency.entrySet().stream().sorted(Map.Entry.comparingByKey(java.util.Comparator.comparing(Currency::getCurrencyCode)))
                .map(entry -> "<tr class='report-total'><td>Разом · " + entry.getKey().getCurrencyCode() + "</td><td class='report-amount'>"
                        + format.formatAmount(entry.getValue(), entry.getKey().getDefaultFractionDigits()) + " " + entry.getKey().getCurrencyCode()
                        + "</td><td>" + countByCurrency.getOrDefault(entry.getKey(), 0L) + "</td><td>100%</td></tr>")
                .collect(Collectors.joining());
        String csrf = (String) request.getSession(false).getAttribute(AuthFilter.CSRF_ATTRIBUTE);
        String table = "<div class='report-table-wrap'><table class='report-table'><thead><tr><th>Категорія</th><th>Сума</th><th>К-сть</th><th>Частка</th></tr></thead>"
                + "<tbody>" + rows + "</tbody><tfoot>" + foot + "</tfoot></table></div>";
        String totalCards = amountByCurrency.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(java.util.Comparator.comparing(Currency::getCurrencyCode)))
                .map(entry -> "<article class='report-card report-card-total'><div class='report-card-top'><strong>Разом · "
                        + entry.getKey().getCurrencyCode() + "</strong><span>100%</span></div><p class='report-amount'>"
                        + format.formatAmount(entry.getValue(), entry.getKey().getDefaultFractionDigits()) + " "
                        + entry.getKey().getCurrencyCode() + "</p><p class='muted'>Кількість: "
                        + countByCurrency.getOrDefault(entry.getKey(), 0L) + "</p></article>")
                .collect(Collectors.joining());
        String cards = "<div class='report-cards'>" + totals.stream().map(total -> {
            String amount = format.formatAmount(total.amount(), total.currency().getDefaultFractionDigits()) + " " + total.currency().getCurrencyCode();
            String percent = total.sharePercent().stripTrailingZeros().toPlainString();
            return "<article class='report-card'><div class='report-card-top'><strong>" + esc(total.categoryName()) + "</strong><span>" + percent
                    + "%</span></div><p class='report-amount'>" + amount + "</p><p class='muted'>Кількість: " + total.count() + "</p>"
                    + "<progress class='share-progress report-share' max='100' value='" + total.sharePercent() + "' aria-label='Частка " + percent + "%'></progress></article>";
        }).collect(Collectors.joining()) + totalCards + "</div>";
        String exportUrl = esc(request.getContextPath()) + "/export?period=" + selection.key()
                + (selection.offset() == 0 ? "" : "&amp;offset=" + selection.offset());
        String reportSummary = amountByCurrency.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(java.util.Comparator.comparing(Currency::getCurrencyCode)))
                .map(entry -> {
                    var summary = analytics.summarize(selected, entry.getKey(), range, null, today);
                    String total = format.formatAmount(summary.total(), entry.getKey().getDefaultFractionDigits())
                            + " " + entry.getKey().getCurrencyCode();
                    String average = format.formatAmount(summary.dailyAverage(), entry.getKey().getDefaultFractionDigits())
                            + " " + entry.getKey().getCurrencyCode();
                    return "<p><strong>" + entry.getKey().getCurrencyCode() + "</strong> · Кількість: " + summary.count()
                            + " · Сума: " + total + " · Середнє за день: " + average + "</p>";
                }).collect(Collectors.joining());
        String reportSummaryBlock = reportSummary.isEmpty() ? "" : "<div class='report-summary' aria-label='Підсумки за період'>"
                + reportSummary + "</div>";
        String body = "<div class='page-heading'><div><p class='eyebrow'>Аналітика</p><h1>Звіти</h1><p class='muted'>Підсумок за категоріями та частка кожної витрати.</p></div></div>"
                + "<section class='panel'><div class='reports-toolbar'><a class='button' href='" + exportUrl + "'>Експорт CSV</a></div>"
                + PeriodBar.render(selection, today, t -> request.getContextPath() + "/reports?period=" + t.key()
                + (t.offset() != 0 ? "&offset=" + t.offset() : "")) + reportSummaryBlock
                + (totals.isEmpty() ? "<div class='empty-state'><span class='empty-icon' aria-hidden='true'>◌</span>"
                + "<h2>Немає даних за цей період</h2><p class='muted'>Підтверджені витрати з’являться у звіті після додавання.</p></div>" : table + cards)
                + "</section>";
        response.getWriter().write(PageLayout.render(request.getContextPath(), "Звіти", "reports", csrf, null, body,
                true, false, false, selection.key(), selection.offset()));
    }

    /** Екранує значення для безпечного вставлення в HTML. */
    private static String esc(String value) { return PageLayout.escape(value); }
}
