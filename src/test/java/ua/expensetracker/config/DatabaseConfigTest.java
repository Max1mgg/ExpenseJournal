package ua.expensetracker.config;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class DatabaseConfigTest {
    @Test void surefireUsesAnInMemoryDatabaseUrl() {
        assertThat(System.getProperty("expense.db.url"))
                .isEqualTo("jdbc:h2:mem:test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
    }

    @Test void connectionCloseReturnsTheConnectionToThePool() throws Exception {
        var first = DatabaseConfig.getConnection();
        try (var statement = first.createStatement(); var result = statement.executeQuery("SELECT 1")) {
            assertThat(result.next()).isTrue();
        }
        first.close();
        assertThat(first.isClosed()).isTrue();
        try (var second = DatabaseConfig.getConnection(); var statement = second.createStatement();
             var result = statement.executeQuery("SELECT 1")) {
            assertThat(result.next()).isTrue();
        }
    }
}
