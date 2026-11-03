package ua.expensetracker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Smoke-тести інфраструктури (етап 1.2).
 *
 * <p>Перевіряють, що фаза {@code test} життєвого циклу Maven працює і що
 * залежності підключені з правильними scope. Після появи справжніх тестів
 * цей клас можна залишити як «страховку» збірки або видалити.
 */
class ProjectSetupSmokeTest {

    @Test
    @DisplayName("Тести виконуються на Java 21 або новішій")
    void runsOnJava21OrNewer() {
        assertThat(Runtime.version().feature()).isGreaterThanOrEqualTo(21);
    }

    @Test
    @DisplayName("Банер містить назву застосунку та версію Java")
    void bannerContainsAppNameAndJavaVersion() {
        assertThat(Main.banner())
                .contains("Журнал витрат")
                .contains("Java " + Runtime.version().feature());
    }

    @Test
    @DisplayName("Драйвер PostgreSQL (scope runtime) доступний у classpath тестів")
    void postgresDriverIsOnTestClasspath() {
        assertThatCode(() -> Class.forName("org.postgresql.Driver"))
                .doesNotThrowAnyException();
    }
}