package ua.expensetracker.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Перевіряє хешування паролів і перевірку відповідності пароля хешу. */
class PasswordHasherTest {
    /** Переконується, що пароль не зберігається у відкритому вигляді та перевіряється правильно. */
    @Test
    void verifiesPasswordWithoutStoringPlainText() {
        PasswordHasher hasher = new PasswordHasher();
        String encoded = hasher.hash("correct horse battery");
        assertThat(encoded).doesNotContain("correct horse battery");
        assertThat(hasher.verify("correct horse battery", encoded)).isTrue();
        assertThat(hasher.verify("wrong password", encoded)).isFalse();
    }
}
