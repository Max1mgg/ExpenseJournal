package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.service.ChartPeriod;
import ua.expensetracker.service.DashboardStats;
import ua.expensetracker.service.DateRange;
import ua.expensetracker.service.ExpenseAnalytics;
import ua.expensetracker.service.ExpenseService;
import ua.expensetracker.util.JsonEscaper;

/** Server-side dashboard markup with shared assets and progressive enhancement. */
final class DashboardRenderer {
    private static final Locale UK = Locale.forLanguageTag("uk-UA");
    private final ExpenseService service;
    private final Clock clock;

    DashboardRenderer(ExpenseService service) { this(service, Clock.systemDefaultZone()); }
    DashboardRenderer(ExpenseService service, Clock clock) {
        this.service = Objects.requireNonNull(service);
        this.clock = Objects.requireNonNull(clock);
    }

    void render(HttpServletRequest request, HttpServletResponse response, long userId,
                String error, String flash) throws IOException {
        render(request, response, userId, error, flash, false);
    }

    void render(HttpServletRequest request, HttpServletResponse response, long userId,
                String error, String flash, boolean flashError) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        String context = request.getContextPath();
        String csrf = (String) request.getSession(false).getAttribute(AuthFilter.CSRF_ATTRIBUTE);
        LocalDate today = LocalDate.now(clock);
        List<Expense> allExpenses = service.findForUser(userId).stream()
                .sorted(Comparator.comparing(Expense::date).reversed().thenComparing(Expense::id, Comparator.reverseOrder())).toList();
        DashboardFilter filter = DashboardFilter.from(request);
        List<Expense> matching = filter(allExpenses, filter, today);
        int size = bounded(request.getParameter("size"), 20, 1, 100);
        int pageCount = Math.max(1, (matching.size() + size - 1) / size);
        int page = bounded(request.getParameter("page"), 1, 1, pageCount);
        List<Expense> entries = matching.stream().skip((long) (page - 1) * size).limit(size).toList();
        Currency currency = Currency.getInstance(service.currencyForUser(userId));
        DashboardStats stats = new ExpenseAnalytics(clock).dashboard(allExpenses);
        ExpenseAnalytics analytics = new ExpenseAnalytics(clock);
        ChartPeriod chartPeriod = ChartPeriod.parse("GET".equalsIgnoreCase(request.getMethod())
                ? request.getParameter("chartPeriod") : null);
        List<Currency> chartCurrencies = chartCurrencies(allExpenses, currency);
        Currency chartCurrency = selectedChartCurrency(request.getParameter("chartCurrency"), chartCurrencies, currency);
        Map<ChartPeriod, ExpenseAnalytics.CategoryBreakdown> chartBreakdowns = new EnumMap<>(ChartPeriod.class);
        for (ChartPeriod period : ChartPeriod.values())
            chartBreakdowns.put(period, analytics.categoryBreakdown(allExpenses, period.range(today), chartCurrency));
        String chartPanel = chartPanel(context, filter, size, page, currency, chartCurrency,
                chartCurrencies, chartPeriod, chartBreakdowns, today);
        String addCategoryOptions = categoryOptions(userId, request.getParameter("categoryForAdd"));
        String errorBlock = error == null ? "" : "<div class='form-error' role='alert'>" + esc(error) + "</div>";
        BigDecimal monthTotal = stats.thisMonth().getOrDefault(currency, BigDecimal.ZERO);
        Object goalValue = request.getSession(false).getAttribute("monthlyGoal");
        BigDecimal goal = goalValue instanceof BigDecimal value ? value : null;
        int goalPercent = goal == null ? 0 : monthTotal.multiply(BigDecimal.valueOf(100))
                .divide(goal, 0, java.math.RoundingMode.HALF_UP).min(BigDecimal.valueOf(100)).intValue();
        String goalPanel = goalPanel(context, csrf, currency, goal, monthTotal, goalPercent);
        String kpis = kpis(stats, currency);
        String groups = expenseGroups(entries, context, csrf, today, currency);
        String filterBar = filters(context, userId, filter, size);
        String pagination = pagination(context, filter, size, page, pageCount);
        String content = "<div class='page-heading dashboard-toolbar'><div><p class='eyebrow'>Особистий фінансовий простір</p>"
                + "<h1>Ваші витрати</h1><p class='muted'>Усі записи та огляд бюджету в одному місці.</p></div>"
                + "<button class='button mobile-add' type='button' data-open-add>＋ Додати</button></div>"
                + errorBlock + kpis + goalPanel + depositPanel(context, csrf, currency)
                + "<div class='dashboard-grid'><div class='primary-column'>"
                + chartPanel
                + "<section class='panel expense-panel' aria-labelledby='expenses-title'><div class='panel-heading'><div><p class='eyebrow'>Журнал</p>"
                + "<h2 id='expenses-title'>Останні витрати</h2></div><label class='select-all-row'><input id='select-all' type='checkbox'> Вибрати видимі</label></div>"
                + filterBar
                + (entries.isEmpty() ? emptyState() : "<div class='expense-groups'>" + groups + "</div>")
                + pagination + bulkForm(context, csrf, entries.size()) + "</section></div>"
                + "<aside class='expense-aside' aria-label='Форма витрати'><dialog id='add-expense-dialog' class='sheet-dialog' open>"
                + "<div class='dialog-heading'><div><p class='eyebrow'>Новий запис</p><h2>Нова витрата</h2></div>"
                + "<button class='icon-button mobile-dialog-close' type='button' data-close-dialog aria-label='Закрити'>×</button></div>"
                + addForm(context, csrf, currency, today, request, addCategoryOptions, error) + "</dialog></aside></div>"
                + deleteDialog() + goalDialog(context, csrf, goal) + "<div id='edit-dialogs'>" + editDialogs(entries, context, csrf, today) + "</div>";
        response.getWriter().write(PageLayout.render(context, "Витрати", "dashboard", csrf, flash, content, true, true, flashError));
    }

    private static String depositPanel(String context, String csrf, Currency currency) {
        return "<section class='panel deposit-panel'><form method='post' action='" + esc(context)
                + "/dashboard' class='deposit-form'>" + PageLayout.csrfInput(csrf)
                + "<input type='hidden' name='action' value='deposit'><div class='field'><label for='deposit-amount'>Поповнити гаманець</label>"
                + "<input id='deposit-amount' name='amount' type='number' min='0.01' max='1000000000' step='0.01' required>"
                + "<span class='help-text'>Сума у " + esc(currency.getCurrencyCode()) + "</span></div>"
                + "<button class='button button-secondary' type='submit'>Поповнити</button></form></section>";
    }

    private String kpis(DashboardStats stats, Currency currency) {
        BigDecimal month = stats.thisMonth().getOrDefault(currency, BigDecimal.ZERO);
        BigDecimal all = stats.allTime().getOrDefault(currency, BigDecimal.ZERO);
        BigDecimal daily = stats.dailyAverage().getOrDefault(currency, BigDecimal.ZERO);
        BigDecimal change = stats.monthlyChangePercent().get(currency);
        String trend = change == null ? "Немає даних за минулий місяць" :
                (change.signum() > 0 ? "▲ " + decimal(change.abs()) + "% більше" : change.signum() < 0
                        ? "▼ " + decimal(change.abs()) + "% менше" : "Без змін · 0%");
        String trendClass = change == null || change.signum() == 0 ? "text-muted" : change.signum() > 0 ? "text-danger" : "text-success";
        return "<section class='kpi-grid' aria-label='Підсумки витрат'>"
                + kpi("Витрачено цього місяця", money(month, currency), "")
                + kpi("Зміна до минулого місяця", trend, trendClass)
                + kpi("Витрачено за весь час", money(all, currency), "")
                + kpi("Середнє за день", money(daily, currency), "") + "</section>";
    }

    private static String kpi(String label, String value, String extraClass) {
        return "<article class='card kpi-card'><div class='kpi-label'>" + label + "</div><p class='kpi-value " + extraClass + "'>" + value + "</p></article>";
    }

    private static String goalPanel(String context, String csrf, Currency currency, BigDecimal goal,
                                    BigDecimal monthTotal, int progress) {
        String goalText = goal == null ? "Ціль не задано" : money(monthTotal, currency) + " із " + money(goal, currency);
        String progressElement = goal == null ? "" : "<progress class='goal-progress' max='100' value='" + progress
                + "' aria-label='Виконання місячного орієнтиру: " + progress + "%'></progress>";
        return "<section class='panel goal-panel' aria-labelledby='goal-title'><div><h2 id='goal-title'>Місячний орієнтир</h2>"
                + "<span class='goal-meta'>" + goalText + " · діє до виходу</span></div><div class='goal-progress-wrap'>" + progressElement
                + "</div><button class='button button-secondary goal-form-trigger' type='button' data-open-dialog='goal-dialog'>"
                + (goal == null ? "Задати ціль" : "Змінити") + "</button></section>";
    }

    private String addForm(String context, String csrf, Currency currency, LocalDate today, HttpServletRequest request,
                           String options, String error) {
        String selected = value(request, "category", "");
        String optionsWithSelection = options.replace("value='" + esc(selected) + "'", "value='" + esc(selected) + "' selected");
        String amountError = fieldError(error, "amount", "сум");
        String dateError = fieldError(error, "date", "дат");
        String categoryError = fieldError(error, "category", "категор");
        return "<form id='expense-form' method='post' action='" + esc(context) + "/dashboard' class='expense-form'>" + PageLayout.csrfInput(csrf)
                + "<input type='hidden' name='action' value='add'><div class='field'><label for='amount'>Сума</label><div class='input-with-action'>"
                + "<input id='amount' name='amount' type='number' inputmode='decimal' min='0.01' max='1000000000' step='0.01' value='" + esc(value(request, "amount", ""))
                + "' required aria-invalid='" + (!amountError.isEmpty()) + "' aria-describedby='amount-unit amount-error'></div>"
                + "<span id='amount-unit' class='help-text'>Сума у " + esc(currency.getCurrencyCode()) + "</span>" + errorSpan("amount-error", amountError) + "</div>"
                + "<div class='quick-amounts' aria-label='Швидке додавання суми'>"
                + "<button class='chip-button' type='button' data-add-amount='100'>+100</button><button class='chip-button' type='button' data-add-amount='500'>+500</button>"
                + "<button class='chip-button' type='button' data-add-amount='1000'>+1000</button></div>"
                + "<div class='field'><label for='date'>Дата</label><input id='date' name='date' type='date' max='" + today + "' value='"
                + esc(value(request, "date", today.toString())) + "' required aria-invalid='" + (!dateError.isEmpty()) + "' aria-describedby='date-error'>"
                + errorSpan("date-error", dateError) + "</div><div class='field'><label for='category'>Категорія</label>"
                + "<select id='category' name='category' required aria-invalid='" + (!categoryError.isEmpty()) + "' aria-describedby='category-error'>"
                + "<option value=''>Оберіть категорію</option>" + optionsWithSelection + "</select>" + errorSpan("category-error", categoryError) + "</div>"
                + "<div class='field'><label for='description'>Опис <span class='muted'>(необов’язково)</span></label>"
                + "<input id='description' name='description' maxlength='255' value='" + esc(value(request, "description", ""))
                + "' placeholder='Наприклад: обід'></div><div class='form-actions'><button class='button' type='submit'>Додати витрату</button></div></form>";
    }

    private String expenseGroups(List<Expense> entries, String context, String csrf, LocalDate today, Currency currency) {
        Map<LocalDate, List<Expense>> groups = new LinkedHashMap<>();
        entries.stream().filter(item -> item.status() != ExpenseStatus.CANCELLED)
                .forEach(item -> groups.computeIfAbsent(item.date(), ignored -> new ArrayList<>()).add(item));
        return groups.entrySet().stream().map(entry -> "<section class='expense-group'><h3 class='group-title'>"
                + groupDate(entry.getKey(), today) + "</h3><div class='expense-list'>"
                + entry.getValue().stream().map(item -> expenseRow(item, context, csrf, today, currency)).collect(Collectors.joining())
                + "</div></section>").collect(Collectors.joining());
    }

    private String expenseRow(Expense expense, String context, String csrf, LocalDate today, Currency currency) {
        String description = expense.description() == null || expense.description().isBlank() ? "Без опису" : expense.description();
        int palette = Math.floorMod(Objects.hashCode(expense.category().id()), 8);
        String rowId = Long.toString(expense.id());
        return "<article class='expense-row' data-search='" + esc((description + " " + expense.category().name()).toLowerCase(UK)) + "'>"
                + "<span class='category-mark palette-" + palette + "' aria-hidden='true'></span><input class='expense-check' type='checkbox'"
                + " name='expenseIds' value='" + rowId + "' form='bulk-delete-form' aria-label='Вибрати витрату «" + esc(description) + "»'>"
                + "<div class='expense-main'><span class='expense-description'>" + esc(description) + "</span><div class='expense-subline'>"
                + "<span class='category-chip palette-" + palette + "'>" + esc(expense.category().name()) + "</span><time datetime='" + expense.date() + "'>"
                + esc(dateLabel(expense.date())) + "</time></div></div><strong class='expense-amount'>−" + money(expense.money().amount(), currency) + "</strong>"
                + "<details class='expense-menu'><summary aria-label='Дії з витратою'>⋯</summary><div class='menu-items'>"
                + "<form method='post' action='" + esc(context) + "/dashboard'>" + PageLayout.csrfInput(csrf)
                + "<input type='hidden' name='action' value='repeat'><input type='hidden' name='expenseId' value='" + rowId + "'>"
                + "<button class='menu-action' type='submit'>Повторити</button></form>"
                + "<button class='menu-action' type='button' data-open-dialog='edit-dialog-" + rowId + "'>Редагувати</button>"
                + "<button class='menu-action menu-action-danger' type='button' data-confirm-form='delete-form-" + rowId + "'>Видалити</button>"
                + "</div></details><form id='delete-form-" + rowId + "' method='post' action='" + esc(context) + "/dashboard' hidden>"
                + PageLayout.csrfInput(csrf) + "<input type='hidden' name='action' value='delete'><input type='hidden' name='expenseId' value='" + rowId + "'></form></article>";
    }

    private String editDialogs(List<Expense> entries, String context, String csrf, LocalDate today) {
        return entries.stream().filter(item -> item.status() != ExpenseStatus.CANCELLED).map(item -> {
            String id = Long.toString(item.id());
            String selectedOptions = categoryOptions(item.userId(), Long.toString(item.category().id()));
            return "<dialog id='edit-dialog-" + id + "' class='dialog-card'><div class='dialog-heading'><div><p class='eyebrow'>Зміна запису</p>"
                    + "<h2>Редагувати витрату</h2></div><button class='icon-button' type='button' data-close-dialog aria-label='Закрити'>×</button></div>"
                    + "<form method='post' action='" + esc(context) + "/dashboard'>" + PageLayout.csrfInput(csrf)
                    + "<input type='hidden' name='action' value='edit'><input type='hidden' name='expenseId' value='" + id + "'>"
                    + "<div class='field'><label for='edit-amount-" + id + "'>Сума</label><input id='edit-amount-" + id + "' name='amount' type='number' min='0.01' max='1000000000' step='0.01' value='"
                    + item.money().amount().toPlainString() + "' required></div><div class='field'><label for='edit-date-" + id + "'>Дата</label><input id='edit-date-" + id
                    + "' name='date' type='date' max='" + today + "' value='" + item.date() + "' required></div><div class='field'><label for='edit-description-" + id
                    + "'>Опис</label><input id='edit-description-" + id + "' name='description' maxlength='255' value='" + esc(Objects.toString(item.description(), ""))
                    + "'></div><div class='field'><label for='edit-category-" + id + "'>Категорія</label><select id='edit-category-" + id + "' name='category' required>"
                    + selectedOptions + "</select></div><div class='dialog-actions'><button class='button button-quiet' type='button' data-close-dialog>Скасувати</button>"
                    + "<button class='button' type='submit'>Зберегти</button></div></form></dialog>";
        }).collect(Collectors.joining());
    }

    private String categoryOptions(long userId, String selected) {
        return service.categoriesForUser(userId).stream().map(category -> "<option value='" + category.id() + "' "
                + (Objects.equals(Long.toString(category.id()), selected) ? "selected" : "") + ">" + esc(category.name()) + "</option>")
                .collect(Collectors.joining());
    }

    private static List<Currency> chartCurrencies(List<Expense> expenses, Currency primary) {
        TreeSet<Currency> currencies = new TreeSet<>(Comparator.comparing(Currency::getCurrencyCode));
        expenses.stream().filter(item -> item.status() == ExpenseStatus.CONFIRMED)
                .map(item -> item.money().currency()).filter(currency -> !currency.equals(primary)).forEach(currencies::add);
        List<Currency> result = new ArrayList<>();
        result.add(primary);
        result.addAll(currencies);
        return List.copyOf(result);
    }

    private static Currency selectedChartCurrency(String requested, List<Currency> options, Currency primary) {
        if (requested == null) return primary;
        return options.stream().filter(currency -> currency.getCurrencyCode().equals(requested)).findFirst().orElse(primary);
    }

    private static String chartPanel(String context, DashboardFilter filter, int size, int page,
                                     Currency primaryCurrency, Currency currency, List<Currency> currencies,
                                     ChartPeriod selected, Map<ChartPeriod, ExpenseAnalytics.CategoryBreakdown> breakdowns,
                                     LocalDate today) {
        ExpenseAnalytics.CategoryBreakdown active = breakdowns.get(selected);
        DateRange range = selected.range(today);
        String formattedTotal = money(active.total(), currency);
        String tabHtml = chartTabs(context, filter, size, page, primaryCurrency, currency, selected);
        String currencyControl = currencies.size() < 2 ? "" : chartCurrencyControl(context, filter, size, page,
                selected, primaryCurrency, currency, currencies);
        String empty = active.slices().isEmpty() ? "" : " hidden";
        String emptyClass = active.slices().isEmpty() ? " is-empty" : "";
        String json = chartDataJson(selected, currency, breakdowns, today);
        return "<section class='panel chart-panel' id='chart' aria-labelledby='chart-title'><div class='panel-heading chart-heading'><div><p class='eyebrow'>Огляд</p>"
                + "<h2 id='chart-title'>Витрати за категоріями</h2></div></div><div class='chart-controls'>" + tabHtml + currencyControl
                + "</div><div class='chart-period-summary'><span class='muted' id='chart-period-label'>" + esc(periodLabel(selected, range))
                + "</span><strong id='chart-period-total'>" + esc(formattedTotal) + "</strong></div>"
                + "<div class='chart-wrap" + emptyClass + "' id='category-chart-panel' role='tabpanel' aria-labelledby='chart-tab-"
                + selected.parameter() + "'><canvas id='category-chart' aria-label='Діаграма витрат за категоріями' role='img'></canvas>"
                + "<div class='chart-center'><span>Разом</span><strong id='chart-center-total'>" + esc(formattedTotal) + "</strong></div>"
                + "<p class='chart-empty' id='chart-empty'" + empty + ">Немає витрат за цей період</p></div>"
                + "<div class='chart-legend' id='chart-legend' aria-label='Легенда категорій'>" + chartLegend(active, currency)
                + "</div><script type='application/json' id='chart-data'>" + json + "</script></section>";
    }

    private static String chartTabs(String context, DashboardFilter filter, int size, int page, Currency primaryCurrency,
                                    Currency currency, ChartPeriod selected) {
        StringBuilder html = new StringBuilder("<nav class='chart-tabs' id='chart-period-tabs' role='tablist' aria-label='Період діаграми'>");
        String[] labels = {"День", "Тиждень", "Місяць", "Рік"};
        ChartPeriod[] periods = ChartPeriod.values();
        for (int i = 0; i < periods.length; i++) {
            ChartPeriod period = periods[i];
            boolean active = period == selected;
            html.append("<a class='chart-tab").append(active ? " is-active'" : "'")
                    .append(" role='tab' aria-selected='").append(active).append("' href='")
                    .append(esc(chartHref(context, filter, size, page, primaryCurrency, currency, period)))
                    .append("' id='chart-tab-").append(period.parameter()).append("' aria-controls='category-chart-panel' tabindex='")
                    .append(active ? "0" : "-1").append("' data-chart-period='").append(period.parameter()).append("'>")
                    .append(labels[i]).append("</a>");
        }
        return html.append("</nav>").toString();
    }

    private static String chartCurrencyControl(String context, DashboardFilter filter, int size, int page,
                                               ChartPeriod period, Currency primary, Currency selected,
                                               List<Currency> currencies) {
        StringBuilder html = new StringBuilder("<form class='chart-currency-form' method='get' action='")
                .append(esc(context)).append("/dashboard#chart'><input type='hidden' name='chartPeriod' id='chart-currency-period' value='")
                .append(period.parameter()).append("'>");
        appendDashboardFilterInputs(html, filter, size, page);
        html.append("<label class='sr-only' for='chart-currency'>Валюта діаграми</label><select class='filter-control' id='chart-currency' name='chartCurrency'>");
        for (Currency currency : currencies) html.append("<option value='").append(currency.getCurrencyCode()).append("' ")
                .append(currency.equals(selected) ? "selected" : "").append(">")
                .append(currency.getCurrencyCode()).append(currency.equals(primary) ? " · основний гаманець" : "").append("</option>");
        return html.append("</select><button class='button button-secondary' type='submit'>Показати</button></form>").toString();
    }

    private static void appendDashboardFilterInputs(StringBuilder html, DashboardFilter filter, int size, int page) {
        if (!"all".equals(filter.period())) hiddenInput(html, "period", filter.period());
        if (!filter.categoryId().isBlank()) hiddenInput(html, "category", filter.categoryId());
        if (!filter.query().isBlank()) hiddenInput(html, "q", filter.query());
        if (size != 20) hiddenInput(html, "size", Integer.toString(size));
        if (page > 1) hiddenInput(html, "page", Integer.toString(page));
    }

    private static void hiddenInput(StringBuilder html, String name, String value) {
        html.append("<input type='hidden' name='").append(name).append("' value='").append(esc(value)).append("'>");
    }

    private static String chartHref(String context, DashboardFilter filter, int size, int page, Currency primary,
                                   Currency currency, ChartPeriod period) {
        List<String> params = new ArrayList<>();
        params.add("chartPeriod=" + encode(period.parameter()));
        if (!currency.equals(primary)) params.add("chartCurrency=" + encode(currency.getCurrencyCode()));
        if (!"all".equals(filter.period())) params.add("period=" + encode(filter.period()));
        if (!filter.categoryId().isBlank()) params.add("category=" + encode(filter.categoryId()));
        if (!filter.query().isBlank()) params.add("q=" + encode(filter.query()));
        if (size != 20) params.add("size=" + size);
        if (page > 1) params.add("page=" + page);
        String path = context.isBlank() ? "" : context;
        return (params.size() == 1 ? "" : path + "/dashboard") + "?" + String.join("&", params) + "#chart";
    }

    private static String chartLegend(ExpenseAnalytics.CategoryBreakdown breakdown, Currency currency) {
        if (breakdown.slices().isEmpty()) return "<p class='muted'>Немає витрат за цей період</p>";
        return breakdown.slices().stream().map(item -> "<div class='legend-item'><span class='chart-dot palette-"
                + colorIndex(item.categoryId()) + "' aria-hidden='true'></span><span class='legend-label'>" + esc(item.name())
                + "</span><span class='legend-value'>" + money(item.amount(), currency) + " · " + decimal(item.sharePercent())
                + "%</span></div>").collect(Collectors.joining());
    }

    private static String chartDataJson(ChartPeriod selected, Currency currency,
                                        Map<ChartPeriod, ExpenseAnalytics.CategoryBreakdown> breakdowns, LocalDate today) {
        StringBuilder json = new StringBuilder("{\"selected\":").append(jsonString(selected.parameter()))
                .append(",\"currency\":").append(jsonString(currency.getCurrencyCode())).append(",\"periods\":{");
        ChartPeriod[] periods = ChartPeriod.values();
        for (int i = 0; i < periods.length; i++) {
            ChartPeriod period = periods[i];
            if (i > 0) json.append(',');
            ExpenseAnalytics.CategoryBreakdown breakdown = breakdowns.get(period);
            json.append(jsonString(period.parameter())).append(":{\"label\":").append(jsonString(periodLabel(period, period.range(today))))
                    .append(",\"total\":").append(jsonString(breakdown.total().toPlainString())).append(",\"slices\":[");
            for (int sliceIndex = 0; sliceIndex < breakdown.slices().size(); sliceIndex++) {
                ExpenseAnalytics.Slice slice = breakdown.slices().get(sliceIndex);
                if (sliceIndex > 0) json.append(',');
                json.append("{\"id\":").append(slice.categoryId() == null ? "null" : slice.categoryId())
                        .append(",\"name\":").append(jsonString(slice.name())).append(",\"amount\":")
                        .append(jsonString(slice.amount().toPlainString())).append(",\"sharePercent\":")
                        .append(jsonString(slice.sharePercent().toPlainString())).append(",\"color\":")
                        .append(colorIndex(slice.categoryId())).append('}');
            }
            json.append("]}");
        }
        return json.append("}}").toString();
    }

    private static String jsonString(String value) { return "\"" + JsonEscaper.escape(value) + "\""; }

    private static int colorIndex(Long categoryId) {
        return Math.floorMod(categoryId == null ? 0 : Long.hashCode(categoryId), 8);
    }

    private static String periodLabel(ChartPeriod period, DateRange range) {
        return switch (period) {
            case DAY -> range.from().format(DateTimeFormatter.ofPattern("d MMMM yyyy", UK));
            case WEEK -> {
                if (range.from().getYear() == range.to().getYear())
                    yield range.from().format(DateTimeFormatter.ofPattern("d MMM", UK)) + " – "
                            + range.to().format(DateTimeFormatter.ofPattern("d MMM", UK));
                yield range.from().format(DateTimeFormatter.ofPattern("d MMM yyyy", UK)) + " – "
                        + range.to().format(DateTimeFormatter.ofPattern("d MMM yyyy", UK));
            }
            case MONTH -> capitalize(range.from().format(DateTimeFormatter.ofPattern("LLLL yyyy", UK)));
            case YEAR -> Integer.toString(range.from().getYear());
        };
    }

    private static String capitalize(String value) {
        return value.isEmpty() ? value : value.substring(0, 1).toUpperCase(UK) + value.substring(1);
    }

    private String filters(String context, long userId, DashboardFilter filter, int size) {
        String period = filter.period();
        String base = "&category=" + encode(filter.categoryId()) + "&q=" + encode(filter.query()) + "&size=" + size + "&page=1";
        String[] values = {"all", "today", "week", "month"};
        String[] labels = {"Усе", "Сьогодні", "Тиждень", "Місяць"};
        StringBuilder html = new StringBuilder("<form class='filter-bar' method='get' action='").append(esc(context)).append("/dashboard'>");
        html.append("<input type='hidden' name='period' id='filter-period' value='").append(esc(period))
                .append("'><input type='hidden' name='page' value='1'><div class='period-segments' aria-label='Період'>");
        for (int i = 0; i < values.length; i++) {
            html.append("<a class='period-link").append(values[i].equals(period) ? " is-active' aria-current='page'" : "'")
                    .append(" href='").append(esc(context)).append("/dashboard?period=").append(values[i]).append(base).append("'>")
                    .append(labels[i]).append("</a>");
        }
        String categoryOptions = categoryOptions(userId, filter.categoryId());
        return html.append("</div><label class='sr-only' for='filter-category'>Категорія</label><select class='filter-control' id='filter-category' name='category'>")
                .append("<option value=''>Усі категорії</option>").append(categoryOptions).append("</select>")
                .append("<label class='sr-only' for='live-search'>Пошук витрат</label><input class='search-control' id='live-search' name='q' type='search' value='")
                .append(esc(filter.query())).append("' placeholder='Пошук витрат'><input id='filter-size' type='hidden' name='size' value='").append(size)
                .append("'><div class='filter-actions'><button class='button button-secondary' type='submit'>Застосувати</button><a class='button button-quiet' id='reset-filters' href='")
                .append(esc(context)).append("/dashboard'>Скинути</a></div></form>").toString();
    }

    private static String pagination(String context, DashboardFilter filter, int size, int page, int pages) {
        String query = "period=" + encode(filter.period()) + "&category=" + encode(filter.categoryId()) + "&q=" + encode(filter.query()) + "&size=" + size;
        return "<nav class='pagination' aria-label='Пагінація'><a href='" + esc(context) + "/dashboard?" + query + "&page=" + Math.max(1, page - 1)
                + "' aria-disabled='" + (page <= 1) + "'>← Назад</a><span>Сторінка " + page + " з " + pages + "</span><a href='"
                + esc(context) + "/dashboard?" + query + "&page=" + Math.min(pages, page + 1) + "' aria-disabled='" + (page >= pages) + "'>Далі →</a></nav>";
    }

    private static String bulkForm(String context, String csrf, int displayed) {
        return "<form id='bulk-delete-form' method='post' action='" + esc(context) + "/dashboard'>" + PageLayout.csrfInput(csrf)
                + "<input type='hidden' name='action' value='deleteSelected'><div class='bulk-actions' id='bulk-actions' aria-hidden='true'>"
                + "<span id='selected-count'>Вибрано: 0</span><button class='button button-danger' id='delete-selected' type='submit' disabled>Видалити вибрані</button>"
                + "<button class='button button-quiet' id='cancel-selection' type='button'>Скасувати</button></div></form>";
    }

    private static String deleteDialog() {
        return "<dialog id='confirm-dialog' class='dialog-card'><div class='dialog-heading'><div><p class='eyebrow'>Підтвердження</p>"
                + "<h2>Видалити записи?</h2></div><button class='icon-button' type='button' data-close-dialog aria-label='Закрити'>×</button></div>"
                + "<p class='muted'>Видалити вибрані записи (<span id='confirm-count'>1</span>)? Цю дію не можна скасувати.</p>"
                + "<div class='dialog-actions'><button class='button button-quiet' type='button' data-close-dialog>Скасувати</button>"
                + "<button class='button button-danger' id='confirm-action' type='button'>Видалити</button></div></dialog>";
    }

    private static String goalDialog(String context, String csrf, BigDecimal goal) {
        return "<dialog id='goal-dialog' class='dialog-card goal-dialog'><div class='dialog-heading'><div><p class='eyebrow'>Бюджет</p>"
                + "<h2>Місячний орієнтир</h2></div><button class='icon-button' type='button' data-close-dialog aria-label='Закрити'>×</button></div>"
                + "<form method='post' action='" + esc(context) + "/dashboard'>" + PageLayout.csrfInput(csrf)
                + "<input type='hidden' name='action' value='budget'><div class='field'><label for='budget'>Сума орієнтиру</label>"
                + "<input id='budget' name='budget' type='number' min='0.01' step='0.01' value='" + (goal == null ? "" : goal.toPlainString())
                + "' placeholder='Необов’язково'></div><div class='dialog-actions'><button class='button button-quiet' type='button' data-close-dialog>Скасувати</button>"
                + "<button class='button' type='submit'>Зберегти</button></div></form></dialog>";
    }

    private static String emptyState() {
        return "<div class='empty-state'><span class='empty-icon' aria-hidden='true'>＋</span><h3>Витрат поки немає</h3>"
                + "<p class='muted'>Додайте перший запис, щоб побачити підсумки й діаграму.</p>"
                + "<button class='button' type='button' data-open-add>Додати першу витрату</button></div>";
    }

    private static String fieldError(String error, String... markers) {
        if (error == null) return "";
        String lower = error.toLowerCase(UK);
        for (String marker : markers) if (lower.contains(marker)) return error;
        return "";
    }
    private static String errorSpan(String id, String message) {
        return "<span class='field-error' id='" + id + "'" + (message.isEmpty() ? " hidden" : "") + ">" + esc(message) + "</span>";
    }
    private static List<Expense> filter(List<Expense> expenses, DashboardFilter filter, LocalDate today) {
        LocalDate from = switch (filter.period()) {
            case "today" -> today;
            case "week" -> today.with(java.time.DayOfWeek.MONDAY);
            case "month" -> today.withDayOfMonth(1);
            default -> null;
        };
        return expenses.stream().filter(item -> item.status() != ExpenseStatus.CANCELLED)
                .filter(item -> from == null || !item.date().isBefore(from))
                .filter(item -> filter.categoryId().isBlank() || Long.toString(item.category().id()).equals(filter.categoryId()))
                .filter(item -> filter.query().isBlank() || (Objects.toString(item.description(), "") + " " + item.category().name())
                        .toLowerCase(UK).contains(filter.query().toLowerCase(UK))).toList();
    }
    private static int bounded(String raw, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(raw))); }
        catch (RuntimeException ignored) { return fallback; }
    }
    private static String groupDate(LocalDate date, LocalDate today) {
        if (date.equals(today)) return "Сьогодні";
        if (date.equals(today.minusDays(1))) return "Учора";
        return date.format(DateTimeFormatter.ofPattern("d MMMM", UK));
    }
    private static String dateLabel(LocalDate date) { return date.format(DateTimeFormatter.ofPattern("d MMM yyyy", UK)); }
    private static String money(BigDecimal amount, Currency currency) {
        NumberFormat format = NumberFormat.getNumberInstance(UK);
        format.setMinimumFractionDigits(currency.getDefaultFractionDigits());
        format.setMaximumFractionDigits(currency.getDefaultFractionDigits());
        return format.format(amount) + " " + currency.getCurrencyCode();
    }
    private static String decimal(BigDecimal value) { return value.stripTrailingZeros().toPlainString(); }
    private static String value(HttpServletRequest request, String name, String fallback) {
        String value = request.getParameter(name); return value == null ? fallback : value;
    }
    private static String encode(String value) { return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8); }
    private static String esc(String value) { return PageLayout.escape(value); }
}
