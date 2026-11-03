package ua.expensetracker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.expensetracker.web.WebServer;
import ua.expensetracker.config.DatabaseConfig;
import ua.expensetracker.config.SchemaInitializer;
import ua.expensetracker.repository.jdbc.JdbcExpenseRepository;
import ua.expensetracker.repository.jdbc.JdbcUserRepository;
import ua.expensetracker.repository.jdbc.JdbcWalletRepository;
import ua.expensetracker.repository.jdbc.JdbcCategoryRepository;

/**
 * Точка входу застосунку «Журнал витрат».
 *
 * <p>Запускає вбудований вебсервер; за наявності {@code EXPENSE_DB_URL}
 * використовує PostgreSQL, інакше — сховище в пам'яті для навчального запуску.
 */
public final class Main {

    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    private static final String APP_NAME = "Журнал витрат";
    private static final String DEV_VERSION = "dev";

    private Main() {
        // утилітний клас: створювати екземпляри не потрібно
    }

    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        try {
            if (System.getenv("EXPENSE_DB_URL") == null || System.getenv("EXPENSE_DB_URL").isBlank()) {
                WebServer.start(port);
            } else {
                DatabaseConfig database = DatabaseConfig.fromEnvironment();
                new SchemaInitializer().initialize(database);
                WebServer.start(port, new JdbcUserRepository(database::openConnectionUnchecked),
                        new JdbcWalletRepository(database::openConnectionUnchecked),
                        new JdbcCategoryRepository(database::openConnectionUnchecked),
                        new JdbcExpenseRepository(database::openConnectionUnchecked));
            }
            LOGGER.info("{}; вебсервер запущено на порту {}", banner(), port);
        } catch (Exception exception) {
            LOGGER.error("Не вдалося запустити вебсервер", exception);
            throw new IllegalStateException("Application startup failed", exception);
        }
    }

    /**
     * Формує рядок виду «Журнал витрат v1.0-SNAPSHOT (Java 21)».
     */
    static String banner() {
        return "%s v%s (Java %d)".formatted(APP_NAME, version(), Runtime.version().feature());
    }

    /**
     * Версія застосунку з маніфесту JAR (Implementation-Version).
     * Під час запуску з IDE маніфесту немає, тому повертається «dev».
     */
    static String version() {
        String implementationVersion = Main.class.getPackage().getImplementationVersion();
        return implementationVersion != null ? implementationVersion : DEV_VERSION;
    }
}
