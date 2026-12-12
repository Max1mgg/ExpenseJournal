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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.service.ChartPeriod;
import ua.expensetracker.service.DateRange;
import ua.expensetracker.service.ExpenseAnalytics;
import ua.expensetracker.service.ExpenseService;
import ua.expensetracker.service.PeriodSelection;
import ua.expensetracker.util.JsonEscaper;

/** Формує HTML дашборду з показниками, графіком, списком витрат і формами. */
final class DashboardRenderer {
    private static final Locale UK = Locale.forLanguageTag("uk-UA");
    private final ExpenseService service;
    private final Clock clock;

    /** Створює рендерер дашборду з системним джерелом часу. */
    DashboardRenderer(ExpenseService service) { this(service, Clock.systemDefaultZone()); }
    /** Створює рендерер дашборду з указаним сервісом і джерелом часу. */
    DashboardRenderer(ExpenseService service, Clock clock) {
        this.service = Objects.requireNonNull(service);
        this.clock = Objects.requireNonNull(clock);
    }

    /** Відображає дашборд без ознаки помилки для повідомлення. */
    void render(HttpServletRequest request, HttpServletResponse response, long userId,
                String error, String flash) throws IOException {
        render(request, response, userId, error, flash, false);
    }

    /** Завантажує дані користувача та формує повний HTML дашборду. */
    void render(HttpServletRequest request, HttpServletResponse response, long userId,
                String error, String flash, boolean flashError) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        String context = request.getContextPath();
        var session = request.getSession(false);
        String csrf = (String) session.getAttribute(AuthFilter.CSRF_ATTRIBUTE);
        LocalDate today = LocalDate.now(clock);
        DashboardQuery q = DashboardQuery.from(request);
        DateRange range = q.period().range(today);
        Currency currency = Currency.getInstance(service.currencyForUser(userId));
        List<Expense> all = service.findForUser(userId).stream().filter(e -> e.status() != ExpenseStatus.CANCELLED)
                .sorted(Comparator.comparing(Expense::date).reversed().thenComparing(Expense::id, Comparator.reverseOrder())).toList();
        ExpenseAnalytics analytics = new ExpenseAnalytics();
        var summary = analytics.summarize(all, currency, range, q.period().previousRange(today), today);
        var breakdown = analytics.categoryBreakdown(all, range, currency);
        BigDecimal monthTotal = analytics.summarize(all, currency, ChartPeriod.MONTH.range(today), null, today).total();
        BigDecimal balance = service.walletService().findPrimary(userId).map(w -> w.balance().amount()).orElse(BigDecimal.ZERO);
        String options = categoryOptions(service.categoriesForUser(userId));

        List<Expense> matching = all.stream()
                .filter(e -> range == null || range.contains(e.date()))
                .filter(e -> q.categoryId().isBlank() || Long.toString(e.category().id()).equals(q.categoryId()))
                .filter(e -> q.query().isBlank() || (Objects.toString(e.description(), "") + " " + e.category().name())
                        .toLowerCase(UK).contains(q.query().toLowerCase(UK)))
                .toList();
        int pages = Math.max(1, (matching.size() + q.size() - 1) / q.size());
        int page = Math.min(q.page(), pages);
        List<Expense> entries = matching.stream().skip((long) (page - 1) * q.size()).limit(q.size()).toList();
        BigDecimal goal = session.getAttribute("monthlyGoal") instanceof BigDecimal g ? g : null;
        String exportHref = context + "/export?period=" + q.period().key()
                + (q.period().offset() != 0 ? "&offset=" + q.period().offset() : "");
        String errorBlock = error == null ? "" : "<div class='form-error' role='alert'>" + esc(error) + "</div>";

        String content = "<div class='page-heading dashboard-toolbar'><div><p class='eyebrow'>Особистий фінансовий простір</p>"
                + "<h1>Ваші витрати</h1></div><button class='button mobile-add' type='button' data-open-add>＋ Додати</button></div>"
                + errorBlock + PeriodBar.render(q.period(), today, target -> q.href(context, target, 1))
                + kpis(summary, q.period(), currency, balance)
                + goalPanel(currency, goal, monthTotal)
                + "<div class='dashboard-grid'><div class='primary-column'>" + chartPanel(breakdown, currency)
                + "<section class='panel expense-panel' aria-labelledby='expenses-title'><div class='panel-heading'><div>"
                + "<p class='eyebrow'>Журнал</p><h2 id='expenses-title'>Витрати за період</h2><p class='muted'>Знайдено: " + matching.size()
                + "</p></div><a class='button button-secondary' href='" + esc(exportHref) + "'>Експорт CSV</a></div>"
                + filters(context, q, options)
                + (entries.isEmpty() ? emptyState(all.isEmpty())
                : "<div class='list-toolbar'><label class='select-all-row'><input id='select-all' type='checkbox'> Вибрати всі на сторінці</label></div>"
                + "<div class='expense-groups'>" + expenseGroups(entries, context, csrf, today, currency) + "</div>")
                + pagination(context, q, page, pages) + bulkForm(context, csrf) + "</section></div>"
                + "<aside class='expense-aside' aria-label='Форма витрати'><dialog id='add-expense-dialog' class='sheet-dialog' open>"
                + "<div class='dialog-heading'><div><p class='eyebrow'>Новий запис</p><h2>Нова витрата</h2></div>"
                + "<button class='icon-button mobile-dialog-close' type='button' data-close-dialog aria-label='Закрити'>×</button></div>"
                + addForm(context, csrf, currency, today, request, options, error) + "</dialog></aside></div>"
                + deleteDialog() + goalDialog(context, csrf, goal) + depositDialog(context, csrf) + withdrawDialog(context, csrf)
                + "<div id='edit-dialogs'>" + editDialogs(entries, context, csrf, today, options) + "</div>";
        response.getWriter().write(PageLayout.render(context, "Витрати", "dashboard", csrf, flash, content,
                true, true, flashError, q.period().key(), q.period().offset()));
    }

    /** Формує картки підсумків періоду, зміни, середнього та балансу гаманця. */
    private static String kpis(ExpenseAnalytics.PeriodSummary s, PeriodSelection p, Currency c, BigDecimal balance) {
        String trend; String trendClass = "text-muted"; String caption;
        if (p.all()) { trend = Long.toString(s.count()); caption = "записів за весь час"; }
        else if (s.changePercent() == null) { trend = "—"; caption = "немає даних за попередній період"; }
        else {
            BigDecimal v = s.changePercent();
            trend = (v.signum() > 0 ? "▲ " : v.signum() < 0 ? "▼ " : "") + decimal(v.abs()) + "%";
            trendClass = v.signum() > 0 ? "text-danger" : v.signum() < 0 ? "text-success" : "text-muted";
            caption = "порівняно з попереднім періодом";
        }
        return "<section class='kpi-grid' aria-label='Підсумки'>"
                + kpi("Витрачено за період", money(s.total(), c), s.count() + " " + recordWord(s.count()), "", "")
                + kpi(p.all() ? "Кількість записів" : "Зміна до попереднього", trend, caption, trendClass, "")
                + kpi("Середнє за день", money(s.dailyAverage(), c), "", "", "")
                + kpi("Баланс гаманця", money(balance, c), "", "",
                "<div class='kpi-actions'><button class='button button-secondary kpi-action' type='button' data-open-dialog='deposit-dialog'>Поповнити</button>"
                        + "<button class='button button-secondary kpi-action' type='button' data-open-dialog='withdraw-dialog'>Зняти кошти</button></div>")
                + "</section>";
    }

    /** Створює HTML-картку одного ключового показника. */
    private static String kpi(String label, String value, String caption, String valueClass, String extra) {
        return "<article class='card kpi-card'><div class='kpi-label'>" + label + "</div><p class='kpi-value " + valueClass + "'>" + value + "</p>"
                + (caption.isEmpty() ? "" : "<p class='kpi-caption'>" + caption + "</p>") + extra + "</article>";
    }

    /** Повертає правильну українську форму слова «запис» для числа. */
    private static String recordWord(long n) {
        long t = n % 10, h = n % 100;
        if (t == 1 && h != 11) return "запис";
        return (t >= 2 && t <= 4 && (h < 12 || h > 14)) ? "записи" : "записів";
    }

    /** Формує панель місячного ліміту з прогресом або кнопкою його налаштування. */
    private static String goalPanel(Currency c, BigDecimal goal, BigDecimal monthTotal) {
        if (goal == null) return "<section class='panel goal-panel'><div><h2>Місячний ліміт</h2><span class='goal-meta'>Не задано</span></div>"
                + "<div></div><button class='button button-secondary' type='button' data-open-dialog='goal-dialog'>Задати ліміт</button></section>";
        boolean over = monthTotal.compareTo(goal) > 0;
        int percent = monthTotal.multiply(BigDecimal.valueOf(100)).divide(goal, 0, java.math.RoundingMode.HALF_UP)
                .min(BigDecimal.valueOf(100)).intValue();
        String text = over ? "Перевищено на " + money(monthTotal.subtract(goal), c) : "Залишилось " + money(goal.subtract(monthTotal), c);
        return "<section class='panel goal-panel'><div><h2>Місячний ліміт</h2><span class='goal-meta " + (over ? "text-danger" : "") + "'>"
                + money(monthTotal, c) + " із " + money(goal, c) + " · " + text + "</span></div>"
                + "<progress class='goal-progress" + (over ? " is-over" : "") + "' max='100' value='" + percent
                + "' aria-label='Використано ліміту: " + percent + "%'></progress>"
                + "<button class='button button-secondary' type='button' data-open-dialog='goal-dialog'>Змінити</button></section>";
    }

    /** Формує захищену форму додавання витрати з відновленням введених значень. */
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

    /** Групує записи за датою та формує HTML-перелік груп витрат. */
    private String expenseGroups(List<Expense> entries, String context, String csrf, LocalDate today, Currency currency) {
        Map<LocalDate, List<Expense>> groups = new LinkedHashMap<>();
        entries.stream().filter(item -> item.status() != ExpenseStatus.CANCELLED)
                .forEach(item -> groups.computeIfAbsent(item.date(), ignored -> new ArrayList<>()).add(item));
        return groups.entrySet().stream().map(entry -> "<section class='expense-group'><h3 class='group-title'>"
                + groupDate(entry.getKey(), today) + "</h3><div class='expense-list'>"
                + entry.getValue().stream().map(item -> expenseRow(item, context, csrf, today, currency)).collect(Collectors.joining())
                + "</div></section>").collect(Collectors.joining());
    }

    /** Формує рядок списку витрат із меню дій та формами зміни й видалення. */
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

    /** Створює діалоги редагування для витрат поточної сторінки. */
    private String editDialogs(List<Expense> entries, String context, String csrf, LocalDate today, String options) {
        return entries.stream().filter(item -> item.status() != ExpenseStatus.CANCELLED).map(item -> {
            String id = Long.toString(item.id());
            String selectedOptions = selectOption(options, Long.toString(item.category().id()));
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

    /** Формує HTML-опції для вибору категорій. */
    private static String categoryOptions(List<Category> categories) {
        return categories.stream().map(c -> "<option value='" + c.id() + "'>" + esc(c.name()) + "</option>").collect(Collectors.joining());
    }

    /** Позначає вибрану категорію у готовому наборі HTML-опцій. */
    private static String selectOption(String options, String selectedId) {
        if (selectedId == null || selectedId.isBlank()) return options;
        String needle = "value='" + esc(selectedId) + "'";
        return options.replace(needle, needle + " selected");
    }

    /** Формує панель діаграми, легенди та серіалізованих даних категорій. */
    private static String chartPanel(ExpenseAnalytics.CategoryBreakdown b, Currency c) {
        String body;
        if (b.slices().isEmpty()) {
            body = "<div class='empty-state compact'><p class='muted'>Немає витрат за цей період</p></div>";
        } else {
            String legend = b.slices().stream().map(s -> "<li class='legend-item'><span class='chart-dot palette-" + colorIndex(s.categoryId())
                    + "' aria-hidden='true'></span><span class='legend-label'>" + esc(s.name()) + "</span><span class='legend-share'>"
                    + percent(s.sharePercent()) + "</span><span class='legend-value'>" + money(s.amount(), c) + "</span></li>")
                    .collect(Collectors.joining());
            body = "<div class='chart-layout'><div class='chart-wrap'><canvas id='category-chart' role='img' aria-label='Діаграма витрат за категоріями'></canvas>"
                    + "<div class='chart-center'><span>Разом</span><strong>" + money(b.total(), c) + "</strong></div></div><ul class='chart-legend'>"
                    + legend + "</ul></div>";
        }
        String slices = b.slices().stream().map(s -> "{\"name\":\"" + JsonEscaper.escape(s.name()) + "\",\"amount\":\"" + s.amount().toPlainString()
                + "\",\"color\":" + colorIndex(s.categoryId()) + "}").collect(Collectors.joining(","));
        return "<section class='panel chart-panel' aria-labelledby='chart-title'><div class='panel-heading'><div><p class='eyebrow'>Огляд</p>"
                + "<h2 id='chart-title'>Витрати за категоріями</h2></div></div>" + body
                + "<script type='application/json' id='chart-data'>{\"currency\":\"" + c.getCurrencyCode() + "\",\"slices\":[" + slices + "]}</script></section>";
    }

    /** Обчислює стабільний індекс кольору для ідентифікатора категорії. */
    private static int colorIndex(Long categoryId) { return categoryId == null ? 8 : Math.floorMod(Long.hashCode(categoryId), 8); }

    /** Форматує відсоткове значення з українськими роздільниками. */
    private static String percent(BigDecimal value) {
        NumberFormat f = NumberFormat.getNumberInstance(UK);
        f.setMinimumFractionDigits(0);
        f.setMaximumFractionDigits(1);
        return f.format(value) + "%";
    }

    /** Формує форму фільтрації за категорією та текстовим запитом. */
    private String filters(String context, DashboardQuery q, String options) {
        PeriodSelection p = q.period();
        boolean active = !q.categoryId().isBlank() || !q.query().isBlank();
        String reset = new DashboardQuery(p, "", "", 1, q.size()).href(context, p, 1);
        return "<form class='filter-bar' method='get' action='" + esc(context) + "/dashboard' role='search'>"
                + "<input type='hidden' name='period' value='" + p.key() + "'>"
                + (p.offset() != 0 ? "<input type='hidden' name='offset' value='" + p.offset() + "'>" : "")
                + (q.size() != 20 ? "<input type='hidden' name='size' value='" + q.size() + "'>" : "")
                + "<label class='sr-only' for='filter-category'>Категорія</label><select class='filter-control' id='filter-category' name='category' data-autosubmit>"
                + "<option value=''>Усі категорії</option>" + selectOption(options, q.categoryId()) + "</select>"
                + "<label class='sr-only' for='live-search'>Пошук</label><input class='search-control' id='live-search' name='q' type='search' value='"
                + esc(q.query()) + "' placeholder='Пошук за описом або категорією'>"
                + (active ? "<a class='button button-quiet' href='" + esc(reset) + "'>Скинути</a>" : "")
                + "<noscript><button class='button button-secondary' type='submit'>Знайти</button></noscript></form>";
    }

    /** Формує навігацію між сторінками списку витрат. */
    private static String pagination(String context, DashboardQuery q, int page, int pages) {
        if (pages <= 1) return "";
        return "<nav class='pagination' aria-label='Сторінки'><a href='" + esc(q.href(context, q.period(), Math.max(1, page - 1)))
                + "' aria-disabled='" + (page <= 1) + "'>← Назад</a><span>Сторінка " + page + " з " + pages + "</span><a href='"
                + esc(q.href(context, q.period(), Math.min(pages, page + 1))) + "' aria-disabled='" + (page >= pages) + "'>Далі →</a></nav>";
    }

    /** Створює форму масового видалення вибраних витрат. */
    private static String bulkForm(String context, String csrf) {
        return "<form id='bulk-delete-form' method='post' action='" + esc(context) + "/dashboard'>" + PageLayout.csrfInput(csrf)
                + "<input type='hidden' name='action' value='deleteSelected'><div class='bulk-actions' id='bulk-actions'>"
                + "<span id='selected-count'>Вибрано: 0</span><button class='button button-danger' id='delete-selected' type='submit' disabled>Видалити вибрані</button>"
                + "<button class='button button-quiet' id='cancel-selection' type='button'>Скасувати</button></div></form>";
    }

    /** Створює діалог підтвердження видалення записів. */
    private static String deleteDialog() {
        return "<dialog id='confirm-dialog' class='dialog-card'><div class='dialog-heading'><div><p class='eyebrow'>Підтвердження</p>"
                + "<h2>Видалити записи?</h2></div><button class='icon-button' type='button' data-close-dialog aria-label='Закрити'>×</button></div>"
                + "<p class='muted' id='confirm-text'></p>"
                + "<div class='dialog-actions'><button class='button button-quiet' type='button' data-close-dialog>Скасувати</button>"
                + "<button class='button button-danger' id='confirm-action' type='button'>Видалити</button></div></dialog>";
    }

    /** Створює діалог налаштування місячного орієнтира. */
    private static String goalDialog(String context, String csrf, BigDecimal goal) {
        return "<dialog id='goal-dialog' class='dialog-card goal-dialog'><div class='dialog-heading'><div><p class='eyebrow'>Бюджет</p>"
                + "<h2>Місячний орієнтир</h2></div><button class='icon-button' type='button' data-close-dialog aria-label='Закрити'>×</button></div>"
                + "<form method='post' action='" + esc(context) + "/dashboard'>" + PageLayout.csrfInput(csrf)
                + "<input type='hidden' name='action' value='budget'><div class='field'><label for='budget'>Сума орієнтиру</label>"
                + "<input id='budget' name='budget' type='number' min='0.01' step='0.01' value='" + (goal == null ? "" : goal.toPlainString())
                + "' placeholder='Необов’язково'></div><div class='dialog-actions'><button class='button button-quiet' type='button' data-close-dialog>Скасувати</button>"
                + "<button class='button' type='submit'>Зберегти</button></div></form></dialog>";
    }

    /** Створює діалог поповнення основного гаманця. */
    private static String depositDialog(String context, String csrf) {
        return "<dialog id='deposit-dialog' class='dialog-card goal-dialog'><div class='dialog-heading'><div><p class='eyebrow'>Гаманець</p>"
                + "<h2>Поповнити гаманець</h2></div><button class='icon-button' type='button' data-close-dialog aria-label='Закрити'>×</button></div>"
                + "<form method='post' action='" + esc(context) + "/dashboard'>" + PageLayout.csrfInput(csrf)
                + "<input type='hidden' name='action' value='deposit'><div class='field'><label for='deposit-amount'>Сума поповнення</label>"
                + "<input id='deposit-amount' name='amount' type='number' min='0.01' max='1000000000' step='0.01' required></div>"
                + "<div class='dialog-actions'><button class='button button-quiet' type='button' data-close-dialog>Скасувати</button>"
                + "<button class='button' type='submit'>Поповнити</button></div></form></dialog>";
    }

    /** Створює діалог зняття коштів з основного гаманця. */
    private static String withdrawDialog(String context, String csrf) {
        return "<dialog id='withdraw-dialog' class='dialog-card goal-dialog'><div class='dialog-heading'><div><p class='eyebrow'>Гаманець</p>"
                + "<h2>Зняти кошти з гаманця</h2></div><button class='icon-button' type='button' data-close-dialog aria-label='Закрити'>×</button></div>"
                + "<form method='post' action='" + esc(context) + "/dashboard'>" + PageLayout.csrfInput(csrf)
                + "<input type='hidden' name='action' value='withdraw'><div class='field'><label for='withdraw-amount'>Сума зняття</label>"
                + "<input id='withdraw-amount' name='amount' type='number' min='0.01' max='1000000000' step='0.01' required></div>"
                + "<div class='dialog-actions'><button class='button button-quiet' type='button' data-close-dialog>Скасувати</button>"
                + "<button class='button' type='submit'>Зняти кошти</button></div></form></dialog>";
    }

    /** Повертає повідомлення про відсутність витрат або результатів пошуку. */
    private static String emptyState(boolean noExpensesAtAll) {
        return noExpensesAtAll
                ? "<div class='empty-state'><span class='empty-icon' aria-hidden='true'>＋</span><h3>Витрат поки немає</h3>"
                + "<p class='muted'>Поповніть гаманець і додайте першу витрату.</p><button class='button' type='button' data-open-add>Додати першу витрату</button></div>"
                : "<div class='empty-state'><span class='empty-icon' aria-hidden='true'>◌</span><h3>Нічого не знайдено</h3>"
                + "<p class='muted'>За цей період або з цими фільтрами записів немає.</p></div>";
    }

    /** Повертає повідомлення помилки лише тоді, коли воно стосується заданих маркерів. */
    private static String fieldError(String error, String... markers) {
        if (error == null) return "";
        String lower = error.toLowerCase(UK);
        for (String marker : markers) if (lower.contains(marker)) return error;
        return "";
    }
    /** Формує елемент HTML для відображення помилки поля. */
    private static String errorSpan(String id, String message) {
        return "<span class='field-error' id='" + id + "'" + (message.isEmpty() ? " hidden" : "") + ">" + esc(message) + "</span>";
    }
    /** Формує коротку назву дати для заголовка групи витрат. */
    private static String groupDate(LocalDate date, LocalDate today) {
        if (date.equals(today)) return "Сьогодні";
        if (date.equals(today.minusDays(1))) return "Учора";
        return date.format(DateTimeFormatter.ofPattern("d MMMM", UK));
    }
    /** Форматує дату витрати для її відображення у рядку списку. */
    private static String dateLabel(LocalDate date) { return date.format(DateTimeFormatter.ofPattern("d MMM yyyy", UK)); }
    /** Форматує суму з кількістю десяткових знаків і кодом валюти. */
    private static String money(BigDecimal amount, Currency currency) {
        NumberFormat format = NumberFormat.getNumberInstance(UK);
        format.setMinimumFractionDigits(currency.getDefaultFractionDigits());
        format.setMaximumFractionDigits(currency.getDefaultFractionDigits());
        return format.format(amount) + " " + currency.getCurrencyCode();
    }
    /** Повертає десяткове число без зайвих завершальних нулів. */
    private static String decimal(BigDecimal value) { return value.stripTrailingZeros().toPlainString(); }
    /** Повертає значення параметра запиту або типове значення. */
    private static String value(HttpServletRequest request, String name, String fallback) {
        String value = request.getParameter(name); return value == null ? fallback : value;
    }
    /** Кодує рядок для використання як значення параметра URL. */
    private static String encode(String value) { return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8); }
    /** Екранує текст для безпечного вставлення в HTML. */
    private static String esc(String value) { return PageLayout.escape(value); }
}
