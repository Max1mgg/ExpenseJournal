package ua.expensetracker.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class SchemaInitializer {
    public void initialize(DatabaseConfig database) throws IOException, SQLException {
        String script;
        try (InputStream input = SchemaInitializer.class.getResourceAsStream("/db/schema.sql")) {
            if (input == null) throw new IOException("Database schema resource is missing");
            script = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        script = script.replaceAll("(?m)^\\s*--.*$", "");
        try (Connection connection = database.openConnection(); Statement statement = connection.createStatement()) {
            for (String sql : script.split(";")) {
                if (!sql.isBlank()) statement.execute(sql);
            }
        }
    }
}
