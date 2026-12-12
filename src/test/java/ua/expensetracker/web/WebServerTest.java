package ua.expensetracker.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.CookieManager;
import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.User;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.memory.InMemoryRepository;

/** Перевіряє наскрізні HTTP-сценарії автентифікації, витрат, звітів і захисту. */
class WebServerTest {
    /** Перевіряє коректне декодування українського опису витрати з UTF-8 форми. */
    @Test
    void urlEncodedUkrainianExpenseDescriptionIsDecodedAsUtf8() throws Exception {
        Tomcat tomcat = WebServer.start(0);
        try {
            int port = tomcat.getConnector().getLocalPort();
            String base = "http://localhost:" + port;
            HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
            String credentials = "username=utf8_test&password=secure%20password&passwordRepeat=secure%20password";
            client.send(HttpRequest.newBuilder(URI.create(base + "/register"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(), HttpResponse.BodyHandlers.ofString());
            client.send(HttpRequest.newBuilder(URI.create(base + "/login"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> deposit = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=deposit&amount=1000"))).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(deposit.statusCode()).isEqualTo(302);
            String body = "amount=1.00&date=" + java.time.LocalDate.now() + "&category=1&description=%D0%9E%D0%B1%D1%96%D0%B4";
            HttpResponse<String> add = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, body))).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> dashboard = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());

            assertThat(add.statusCode()).isEqualTo(302);
            assertThat(dashboard.body()).contains("Обід").doesNotContain("Ð");
        } finally { tomcat.stop(); tomcat.destroy(); }
    }

    /** Перевіряє видачу статичних ресурсів із кеш-заголовками та відхилення невідомого ресурсу. */
    @Test
    void servesStaticAssetsWithCachingAndRejectsUnknownAssets() throws Exception {
        Tomcat tomcat = WebServer.start(0);
        try {
            int port = tomcat.getConnector().getLocalPort();
            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> css = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/static/app.css")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(css.statusCode()).isEqualTo(200);
            assertThat(css.headers().firstValue("Content-Type")).hasValueSatisfying(value -> assertThat(value).startsWith("text/css"));
            assertThat(css.headers().firstValue("Cache-Control")).hasValueSatisfying(value -> assertThat(value).startsWith("public"));
            assertThat(css.headers().firstValue("ETag")).isPresent();
            assertThat(css.body()).contains(".input-with-action input { flex: 1 1 0; min-width: 0;");
            HttpResponse<String> chart = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/static/chart.js")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(chart.statusCode()).isEqualTo(200);
            assertThat(chart.headers().firstValue("Content-Type")).hasValueSatisfying(value -> assertThat(value).startsWith("text/javascript"));
            assertThat(chart.body()).contains("Chart").doesNotContain("cdn.jsdelivr.net");
            String etag = css.headers().firstValue("ETag").orElseThrow();
            HttpResponse<String> cached = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/static/app.css"))
                    .header("If-None-Match", etag).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(cached.statusCode()).isEqualTo(304);
            HttpResponse<String> unknown = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/static/../pom.xml")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(unknown.statusCode()).isEqualTo(404);
        } finally { tomcat.stop(); tomcat.destroy(); }
    }

    /** Перевіряє локалізовану валідацію запиту без обов’язкових полів витрати. */
    @Test
    void missingExpenseFieldsShowValidationWithoutServerErrorsOrStackTraces() throws Exception {
        Tomcat tomcat = WebServer.start(0);
        try {
            int port = tomcat.getConnector().getLocalPort();
            String base = "http://localhost:" + port;
            HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
            String credentials = "username=field_test&password=secure%20password&passwordRepeat=secure%20password";
            client.send(HttpRequest.newBuilder(URI.create(base + "/register")).header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(), HttpResponse.BodyHandlers.ofString());
            client.send(HttpRequest.newBuilder(URI.create(base + "/login")).header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(), HttpResponse.BodyHandlers.ofString());
            client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=deposit&amount=1000"))).build(), HttpResponse.BodyHandlers.ofString());
            String today = java.time.LocalDate.now().toString();
            for (String body : new String[]{"date=" + today + "&category=1", "amount=1.00&category=1", "amount=1.00&date=" + today}) {
                HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, body))).build(), HttpResponse.BodyHandlers.ofString());
                assertThat(response.statusCode()).isEqualTo(200);
                assertThat(response.body()).contains("role='alert'").doesNotContain("Exception", "NullPointerException");
            }
        } finally { tomcat.stop(); tomcat.destroy(); }
    }

    /** Перевіряє сторінки входу, захищені маршрути та наскрізні функції дашборду. */
    @Test
    void servesLoginAndProtectsDashboard() throws Exception {
        Tomcat tomcat = WebServer.start(0);
        try {
            int port = tomcat.getConnector().getLocalPort();
            HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
            HttpResponse<String> login = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> dashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> unauthorizedReport = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/reports")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> unauthorizedExport = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/export")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());

            assertThat(login.statusCode()).isEqualTo(200);
            assertThat(login.body()).contains("Журнал витрат");
            assertThat(dashboard.statusCode()).isEqualTo(302);
            assertThat(dashboard.headers().firstValue("Location")).contains("/login");
            assertThat(unauthorizedReport.statusCode()).isEqualTo(302);
            assertThat(unauthorizedExport.statusCode()).isEqualTo(302);

            client = HttpClient.newBuilder().cookieHandler(new CookieManager())
                    .followRedirects(HttpClient.Redirect.NEVER).build();
            String form = "username=student_1&password=secure%20password&passwordRepeat=secure%20password";
            HttpResponse<String> registration = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/register"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> registeredLogin = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login?registered=1"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> loginPost = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> deposit = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=deposit&amount=1000"))).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> authenticatedDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> authenticatedLogin = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> authenticatedRegistration = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/register"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> addExpense = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "amount=12.50&date=" + java.time.LocalDate.now()
                            + "&category=1&description=Lunch"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> addPreviousExpense = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "amount=7.50&date="
                            + java.time.LocalDate.now().minusDays(1) + "&category=1&description=YesterdayLunch"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> updatedDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> weeklyDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port
                    + "/dashboard?period=week")).GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> currentDayDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port
                    + "/dashboard?period=day")).GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> previousDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port
                    + "/dashboard?period=day&offset=-1")).GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> allDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port
                    + "/dashboard?period=all")).GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> shiftedForwardDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port
                    + "/dashboard?period=week&offset=5")).GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> export = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/export"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> previousExport = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port
                    + "/export?period=day&offset=-1")).GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> invalidDate = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "amount=12.50&date=not-a-date&category=1"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> report = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/reports"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> previousReport = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port
                    + "/reports?period=day&offset=-1")).GET().build(), HttpResponse.BodyHandlers.ofString());

            assertThat(registration.statusCode()).isEqualTo(302);
            assertThat(loginPost.statusCode()).isEqualTo(302);
            assertThat(loginPost.headers().firstValue("Location")).contains("/dashboard");
            assertThat(registeredLogin.body()).contains("Акаунт створено, увійдіть");
            assertThat(authenticatedLogin.headers().firstValue("Location")).contains("/dashboard");
            assertThat(authenticatedRegistration.headers().firstValue("Location")).contains("/dashboard");
            assertThat(deposit.statusCode()).isEqualTo(302);
            assertThat(loginPost.headers().firstValue("Set-Cookie").orElse("")).contains("HttpOnly", "SameSite=Lax");
            assertThat(authenticatedDashboard.statusCode()).isEqualTo(200);
            assertThat(authenticatedDashboard.headers().firstValue("Cache-Control")).contains("no-store");
            assertThat(authenticatedDashboard.headers().firstValue("X-Frame-Options")).contains("DENY");
            assertThat(authenticatedDashboard.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
            assertThat(authenticatedDashboard.headers().firstValue("Content-Security-Policy"))
                    .contains("default-src 'self'; img-src 'self' data:; frame-ancestors 'none'");
            assertThat(authenticatedDashboard.body()).contains("/reports", "/export", "/static/app.css", "/static/app.js")
                    .doesNotContain("cdn.jsdelivr.net", "<style", "onclick=", "onsubmit=");
            HttpResponse<String> getLogout = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/logout"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(getLogout.statusCode()).isEqualTo(405);
            assertThat(addExpense.statusCode()).isEqualTo(302);
            assertThat(addPreviousExpense.statusCode()).isEqualTo(302);
            assertThat(invalidDate.statusCode()).isEqualTo(200);
            assertThat(invalidDate.body()).contains("role='alert'", "Дата має бути коректною та не в майбутньому");
            assertThat(updatedDashboard.body()).contains("12,50", "Lunch");
            assertThat(updatedDashboard.body()).contains("Витрачено за період", "Увесь час");
            assertThat(weeklyDashboard.statusCode()).isEqualTo(200);
            assertThat(weeklyDashboard.body()).contains("id='chart-data'", "\"currency\":\"UAH\"", "period-bar");
            assertThat(currentDayDashboard.statusCode()).isEqualTo(200);
            assertThat(currentDayDashboard.body()).contains("Lunch").doesNotContain("YesterdayLunch");
            assertThat(previousDashboard.body()).contains("YesterdayLunch", "offset=-1")
                    .doesNotContain("class='expense-description'>Lunch</span>");
            assertThat(previousDashboard.body()).contains("Учора");
            assertThat(allDashboard.statusCode()).isEqualTo(200);
            assertThat(allDashboard.body()).contains("Увесь час", "Lunch", "YesterdayLunch")
                    .doesNotContain("aria-label='Наступний період'");
            assertThat(shiftedForwardDashboard.statusCode()).isEqualTo(200);
            assertThat(previousDashboard.body()).contains("href='/reports?period=day&amp;offset=-1'",
                    "href='/export?period=day&amp;offset=-1'");
            assertThat(updatedDashboard.body())
                    .contains("category-chart", "id='bulk-delete-form'", "id='select-all'", "id='selected-count'",
                            "id='delete-selected'", "id='live-search'", "+100", "Повторити", "Експорт CSV",
                            "Витрачено за період", "Баланс гаманця", "Поповнити", "period-bar", "id='chart-data'")
                    .doesNotContain("class='nav-link' href='/export?period=month'>Експорт CSV");
            assertThat(export.statusCode()).isEqualTo(200);
            assertThat(export.headers().firstValue("Content-Type")).hasValueSatisfying(value -> assertThat(value).startsWith("text/csv"));
            assertThat(export.body()).contains("Lunch", "YesterdayLunch", "date,amount,currency,category,description");
            assertThat(previousExport.body()).contains("\"YesterdayLunch\"").doesNotContain("\"Lunch\"");
            assertThat(report.statusCode()).isEqualTo(200);
            assertThat(report.body()).contains("20,00 UAH", "report-card-total");
            assertThat(previousReport.body()).contains("7,50 UAH", "period=day&amp;offset=-1",
                    "href='/dashboard?period=day&amp;offset=-1'").doesNotContain("20,00 UAH");
            assertThat(report.body()).contains("Категорія", "Сума", "К-сть", "Частка", "Експорт CSV", "period-bar",
                    "Кількість", "Середнє за день");
        } finally {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    /** Перевіряє відображення помилок відсутньої витрати й гаманця користувача. */
    @Test
    void rendersUkrainianErrorsForMissingExpenseAndWallet() throws Exception {
        var users = new InMemoryRepository<User>();
        var wallets = new InMemoryRepository<Wallet>();
        var categories = new InMemoryRepository<Category>();
        var expenses = new InMemoryRepository<Expense>();
        Tomcat tomcat = WebServer.start(0, users, wallets, categories, expenses);
        try {
            int port = tomcat.getConnector().getLocalPort();
            HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager())
                    .followRedirects(HttpClient.Redirect.NEVER).build();
            String base = "http://localhost:" + port;
            String credentials = "username=student_2&password=secure%20password&passwordRepeat=secure%20password";
            client.send(HttpRequest.newBuilder(URI.create(base + "/register"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(),
                    HttpResponse.BodyHandlers.ofString());
            client.send(HttpRequest.newBuilder(URI.create(base + "/login"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(),
                    HttpResponse.BodyHandlers.ofString());
            client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=deposit&amount=1000"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            String date = java.time.LocalDate.now().toString();
            client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "amount=12.50&date=" + date
                                    + "&category=1&description=Lunch"))).build(),
                    HttpResponse.BodyHandlers.ofString());

            HttpResponse<String> missingExpense = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=edit&expenseId=999&amount=12.50&date="
                                    + date + "&category=1&description=Lunch"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(missingExpense.statusCode()).isEqualTo(302);
            HttpResponse<String> missingExpenseToast = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(missingExpenseToast.body()).contains("class='toast toast-error' role='alert'", "Витрату не знайдено");

            wallets.deleteById(wallets.findAll().getFirst().id());
            HttpResponse<String> missingWallet = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=edit&expenseId=1&amount=12.50&date="
                                    + date + "&category=1&description=Lunch"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(missingWallet.statusCode()).isEqualTo(302);
            HttpResponse<String> missingWalletToast = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(missingWalletToast.body()).contains("class='toast toast-error' role='alert'", "Гаманець не знайдено");
        } finally {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    /** Перевіряє масове видалення вибраних витрат і відмову для порожнього вибору. */
    @Test
    void deletesSelectedExpensesAndRejectsEmptySelection() throws Exception {
        var users = new InMemoryRepository<User>();
        var wallets = new InMemoryRepository<Wallet>();
        var categories = new InMemoryRepository<Category>();
        var expenses = new InMemoryRepository<Expense>();
        Tomcat tomcat = WebServer.start(0, users, wallets, categories, expenses);
        try {
            int port = tomcat.getConnector().getLocalPort();
            String base = "http://localhost:" + port;
            HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager())
                    .followRedirects(HttpClient.Redirect.NEVER).build();
            String credentials = "username=student_3&password=secure%20password&passwordRepeat=secure%20password";
            client.send(HttpRequest.newBuilder(URI.create(base + "/register"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(),
                    HttpResponse.BodyHandlers.ofString());
            client.send(HttpRequest.newBuilder(URI.create(base + "/login"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(),
                    HttpResponse.BodyHandlers.ofString());
            client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=deposit&amount=1000"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            String date = java.time.LocalDate.now().toString();
            for (String description : new String[]{"BulkA", "BulkB"}) {
                client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                                .header("Content-Type", "application/x-www-form-urlencoded")
                                .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "amount=12.50&date=" + date
                                        + "&category=1&description=" + description))).build(),
                        HttpResponse.BodyHandlers.ofString());
            }

            HttpResponse<String> dashboard = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(dashboard.body()).contains("id='bulk-delete-form'", "id='select-all'",
                    "id='selected-count'>Вибрано: 0", "form='bulk-delete-form'",
                    "id='confirm-text'", "disabled>Видалити вибрані");

            HttpResponse<String> emptySelection = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=deleteSelected"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(emptySelection.statusCode()).isEqualTo(302);
            HttpResponse<String> selectionError = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(selectionError.body()).contains("class='toast toast-error' role='alert'", "Оберіть хоча б одну витрату");

            HttpResponse<String> deletion = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=deleteSelected&expenseIds=1&expenseIds=2"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(deletion.statusCode()).isEqualTo(302);

            HttpResponse<String> afterDeletion = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(afterDeletion.body()).contains("Витрат поки немає").doesNotContain("BulkA", "BulkB");
        } finally {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    /** Перевіряє відображення балансу після поповнення та зняття коштів. */
    @Test
    void depositAndWithdrawalUpdateDisplayedBalanceAndExpenseCannotExceedIt() throws Exception {
        Tomcat tomcat = WebServer.start(0);
        try {
            int port = tomcat.getConnector().getLocalPort();
            String base = "http://localhost:" + port;
            HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager())
                    .followRedirects(HttpClient.Redirect.NEVER).build();
            String credentials = "username=deposit_test&password=secure%20password&passwordRepeat=secure%20password";
            client.send(HttpRequest.newBuilder(URI.create(base + "/register")).header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(), HttpResponse.BodyHandlers.ofString());
            client.send(HttpRequest.newBuilder(URI.create(base + "/login")).header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(credentials)).build(), HttpResponse.BodyHandlers.ofString());

            HttpResponse<String> deposit = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=deposit&amount=10"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> afterDeposit = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> withdrawal = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=withdraw&amount=4.25"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> afterWithdrawal = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> rejectedExpense = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "amount=11&date="
                                    + java.time.LocalDate.now() + "&category=1&description=TooMuch"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> secondDeposit = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=deposit&amount=5"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> afterSecondDeposit = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> rejectedWithdrawal = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "action=withdraw&amount=20"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> afterRejectedWithdrawal = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());

            assertThat(deposit.statusCode()).isEqualTo(302);
            assertThat(afterDeposit.body()).contains("Баланс гаманця", "10,00 UAH", "Зняти кошти", "withdraw-dialog",
                    "name='action' value='withdraw'");
            assertThat(withdrawal.statusCode()).isEqualTo(302);
            assertThat(afterWithdrawal.body()).contains("Баланс гаманця", "5,75 UAH", "Кошти знято з гаманця");
            assertThat(rejectedExpense.statusCode()).isEqualTo(200);
            assertThat(rejectedExpense.body()).contains("Недостатньо коштів");
            assertThat(secondDeposit.statusCode()).isEqualTo(302);
            assertThat(afterSecondDeposit.body()).contains("Баланс гаманця", "10,75 UAH");
            assertThat(rejectedWithdrawal.statusCode()).isEqualTo(302);
            assertThat(afterRejectedWithdrawal.body()).contains("Недостатньо коштів", "10,75 UAH");
        } finally {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    /** Додає CSRF-токен із поточної сторінки до даних POST-форми. */
    private static String postForm(HttpClient client, int port, String form) throws Exception {
        HttpResponse<String> dashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                .GET().build(), HttpResponse.BodyHandlers.ofString());
        var matcher = java.util.regex.Pattern.compile("name='_csrf' value='([^']+)'").matcher(dashboard.body());
        if (!matcher.find()) throw new AssertionError("dashboard form has no CSRF token");
        return form + "&_csrf=" + matcher.group(1);
    }
}
