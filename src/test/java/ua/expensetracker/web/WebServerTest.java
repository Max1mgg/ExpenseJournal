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

class WebServerTest {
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
            String today = java.time.LocalDate.now().toString();
            HttpResponse<String> rejected = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("amount=1&date=" + today + "&category=1")).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(rejected.statusCode()).isEqualTo(403);
            for (String body : new String[]{"date=" + today + "&category=1", "amount=1.00&category=1", "amount=1.00&date=" + today}) {
                HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, body))).build(), HttpResponse.BodyHandlers.ofString());
                assertThat(response.statusCode()).isEqualTo(200);
                assertThat(response.body()).contains("role='alert'").doesNotContain("Exception", "NullPointerException");
            }
        } finally { tomcat.stop(); tomcat.destroy(); }
    }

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
            HttpResponse<String> updatedDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> weeklyDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port
                    + "/dashboard?chartPeriod=week")).GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> export = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/export"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> invalidDate = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(postForm(client, port, "amount=12.50&date=not-a-date&category=1"))).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> report = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/reports"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());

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
            assertThat(invalidDate.statusCode()).isEqualTo(200);
            assertThat(invalidDate.body()).contains("role='alert'", "Дата має бути коректною та не в майбутньому");
            assertThat(updatedDashboard.body()).contains("12,50", "Lunch");
            assertThat(weeklyDashboard.statusCode()).isEqualTo(200);
            assertThat(weeklyDashboard.body()).contains("id='chart-data'", "\"day\":", "\"week\":", "\"month\":", "\"year\":",
                    "\"selected\":\"week\"", "role='tab' aria-selected='true' href='?chartPeriod=week#chart'");
            assertThat(updatedDashboard.body()).contains("Витрачено за весь час", "Витрачено цього місяця")
                    .contains("category-chart", "id='bulk-delete-form'", "id='select-all'", "id='selected-count'",
                            "id='delete-selected'", "id='live-search'", "+100", "Повторити", "Експорт CSV")
                    .doesNotContain("Баланс");
            assertThat(export.statusCode()).isEqualTo(200);
            assertThat(export.headers().firstValue("Content-Type")).hasValueSatisfying(value -> assertThat(value).startsWith("text/csv"));
            assertThat(export.body()).contains("Lunch", "date,amount,currency,category,description");
            assertThat(report.statusCode()).isEqualTo(200);
            assertThat(report.body()).contains("12,50 UAH", "report-card-total");
            assertThat(report.body()).contains("Категорія", "Сума", "К-сть", "Частка", "Експорт CSV", "nav");
        } finally {
            tomcat.stop();
            tomcat.destroy();
        }
    }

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
                    "Видалити вибрані записи (", "disabled>Видалити вибрані");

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

    private static String postForm(HttpClient client, int port, String form) throws Exception {
        HttpResponse<String> dashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                .GET().build(), HttpResponse.BodyHandlers.ofString());
        var matcher = java.util.regex.Pattern.compile("name='_csrf' value='([^']+)'").matcher(dashboard.body());
        if (!matcher.find()) throw new AssertionError("dashboard form has no CSRF token");
        return form + "&_csrf=" + matcher.group(1);
    }
}
