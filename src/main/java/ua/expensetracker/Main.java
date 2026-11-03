package ua.expensetracker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.expensetracker.web.WebServer;

/**
 * Точка входу застосунку «Журнал витрат».
 *
 * <p>На етапі 1.2 клас лише підтверджує, що збірка та fat-jar працюють:
 * виводить банер із назвою, версією та версією Java.
 * Повноцінний запуск (ApplicationContext, веб-сервер) з'явиться на наступних етапах.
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
            WebServer.start(port);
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
