package ua.expensetracker.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.CookieManager;
import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.Test;

class WebServerTest {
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

            assertThat(login.statusCode()).isEqualTo(200);
            assertThat(login.body()).contains("Журнал витрат");
            assertThat(dashboard.statusCode()).isEqualTo(302);
            assertThat(dashboard.headers().firstValue("Location")).contains("/login");

            client = HttpClient.newBuilder().cookieHandler(new CookieManager())
                    .followRedirects(HttpClient.Redirect.NEVER).build();
            String form = "username=student_1&password=secure%20password";
            HttpResponse<String> registration = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/register"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> loginPost = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> authenticatedDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> addExpense = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("amount=12.50&date=" + java.time.LocalDate.now()
                            + "&category=1&description=Lunch")).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> updatedDashboard = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> invalidDate = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/dashboard"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("amount=12.50&date=not-a-date&category=1")).build(),
                    HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> report = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/reports"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());

            assertThat(registration.statusCode()).isEqualTo(302);
            assertThat(loginPost.statusCode()).isEqualTo(302);
            assertThat(authenticatedDashboard.statusCode()).isEqualTo(200);
            assertThat(addExpense.statusCode()).isEqualTo(302);
            assertThat(invalidDate.statusCode()).isEqualTo(400);
            assertThat(updatedDashboard.body()).contains("12.50 UAH", "Lunch");
            assertThat(report.statusCode()).isEqualTo(200);
            assertThat(report.body()).contains("Інше", "12.50 UAH");
        } finally {
            tomcat.stop();
            tomcat.destroy();
        }
    }
}
