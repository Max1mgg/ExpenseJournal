package ua.expensetracker;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Перевіряє допоміжні повідомлення класу запуску застосунку. */
class MainTest {
    /** Переконується, що адреса запуску містить локальну URL-адресу з портом. */
    @Test
    void startupAddressShowsTheLocalUrl() {
        assertThat(Main.startupAddress(8080)).isEqualTo("Відкрийте http://localhost:8080");
    }
}
