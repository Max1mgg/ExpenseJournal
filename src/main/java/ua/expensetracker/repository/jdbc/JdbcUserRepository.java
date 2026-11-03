package ua.expensetracker.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import ua.expensetracker.model.User;
import ua.expensetracker.repository.Repository;

public final class JdbcUserRepository implements Repository<User> {
    private final Supplier<Connection> connections;
    public JdbcUserRepository(Supplier<Connection> connections) { this.connections = connections; }

    @Override public User save(User user) {
        String sql = "INSERT INTO users (id,username,password_hash,base_currency,locale) VALUES (?,?,?,?,?)";
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, user.id());
            statement.setString(2, user.username());
            statement.setString(3, user.passwordHash());
            statement.setString(4, user.baseCurrency().getCurrencyCode());
            statement.setString(5, user.locale().toLanguageTag());
            statement.executeUpdate();
            return user;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not save user", exception);
        }
    }

    @Override public Optional<User> findById(Long id) {
        String sql = "SELECT id,username,password_hash,base_currency,locale FROM users WHERE id=?";
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) { return result.next() ? Optional.of(map(result)) : Optional.empty(); }
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not find user", exception);
        }
    }

    @Override public List<User> findAll() {
        String sql = "SELECT id,username,password_hash,base_currency,locale FROM users ORDER BY id";
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (result.next()) users.add(map(result));
            return users;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not list users", exception);
        }
    }

    @Override public boolean deleteById(Long id) {
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement("DELETE FROM users WHERE id=?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not delete user", exception);
        }
    }

    private User map(ResultSet result) throws SQLException {
        return new User(result.getLong("id"), result.getString("username"), result.getString("password_hash"),
                Currency.getInstance(result.getString("base_currency").trim()),
                Locale.forLanguageTag(result.getString("locale")));
    }
}
