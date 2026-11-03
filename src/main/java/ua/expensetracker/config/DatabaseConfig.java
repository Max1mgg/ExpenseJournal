package ua.expensetracker.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

/** Small JDBC connection factory; credentials are supplied through environment variables. */
public final class DatabaseConfig {
    private final String url;
    private final String username;
    private final String password;

    public DatabaseConfig(String url, String username, String password) {
        this.url = Objects.requireNonNull(url);
        this.username = Objects.requireNonNull(username);
        this.password = Objects.requireNonNull(password);
    }

    public static DatabaseConfig fromEnvironment() {
        return new DatabaseConfig(value("EXPENSE_DB_URL", "jdbc:postgresql://localhost:5432/expense_journal"),
                value("EXPENSE_DB_USER", "expense_user"), value("EXPENSE_DB_PASSWORD", ""));
    }

    public Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    public Connection openConnectionUnchecked() {
        try {
            return openConnection();
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not connect to the expense database", exception);
        }
    }

    private static String value(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
