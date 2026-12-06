package ua.expensetracker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.expensetracker.config.ApplicationContext;
import ua.expensetracker.web.WebServer;
import org.apache.catalina.startup.Tomcat;

public final class Main {

    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    private static final String APP_NAME = "Журнал витрат";
    private static final String DEV_VERSION = "dev";

    private Main() {

    }

    public static void main(String[] args) {
        int port = parsePort(System.getenv().getOrDefault("PORT", "8080"));
        String requestedStorage = System.getenv("EXPENSE_STORAGE");
        String storageMode = requestedStorage == null || requestedStorage.isBlank()
                ? "h2" : requestedStorage.toLowerCase(java.util.Locale.ROOT);
        try {
            ApplicationContext application = switch (storageMode) {
                case "in-memory" -> ApplicationContext.inMemory();
                case "h2" -> ApplicationContext.h2();
                default -> throw new IllegalArgumentException("Невідомий EXPENSE_STORAGE: " + requestedStorage);
            };
            LOGGER.info("Вибраний режим сховища: {}", storageMode);
            Tomcat tomcat = WebServer.start(port, application);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try { tomcat.stop(); tomcat.destroy(); }
                catch (Exception exception) { LOGGER.warn("Помилка зупинки вебсервера", exception); }
            }, "expense-journal-shutdown"));
            LOGGER.info("{}; вебсервер запущено. {}", banner(), startupAddress(tomcat.getConnector().getLocalPort()));
            tomcat.getServer().await();
        } catch (Exception exception) {
            LOGGER.error("Не вдалося запустити вебсервер", exception);
            throw new IllegalStateException("Application startup failed", exception);
        }
    }

    static int parsePort(String value) {
        try {
            int port = Integer.parseInt(value);
            if (port < 0 || port > 65535) throw new NumberFormatException();
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("PORT має бути числом від 0 до 65535", exception);
        }
    }

    static String banner() {
        return "%s v%s (Java %d)".formatted(APP_NAME, version(), Runtime.version().feature());
    }

    static String startupAddress(int port) { return "Відкрийте http://localhost:" + port; }

    static String version() {
        String implementationVersion = Main.class.getPackage().getImplementationVersion();
        return implementationVersion != null ? implementationVersion : DEV_VERSION;
    }
}
