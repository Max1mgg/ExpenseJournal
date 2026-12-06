package ua.expensetracker;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MainTest {
    @Test
    void startupAddressShowsTheLocalUrl() {
        assertThat(Main.startupAddress(8080)).isEqualTo("Відкрийте http://localhost:8080");
    }
}
