package ua.expensetracker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Перевіряє базову працездатність тестового середовища та доступність потрібних залежностей. */
class ProjectSetupSmokeTest {

    /** Перевіряє, що тести запущено на Java 21 або новішій версії. */
    @Test
    @DisplayName("Тести виконуються на Java 21 або новішій")
    void runsOnJava21OrNewer() {
        assertThat(Runtime.version().feature()).isGreaterThanOrEqualTo(21);
    }

    /** Переконується, що банер містить назву застосунку та версію Java. */
    @Test
    @DisplayName("Банер містить назву застосунку та версію Java")
    void bannerContainsAppNameAndJavaVersion() {
        assertThat(Main.banner())
                .contains("Журнал витрат")
                .contains("Java " + Runtime.version().feature());
    }

    /** Перевіряє, що драйвер PostgreSQL доступний у тестовому classpath. */
    @Test
    @DisplayName("Драйвер PostgreSQL (scope runtime) доступний у classpath тестів")
    void postgresDriverIsOnTestClasspath() {
        assertThatCode(() -> Class.forName("org.postgresql.Driver"))
                .doesNotThrowAnyException();
    }
}