package ua.expensetracker.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import ua.expensetracker.config.DatabaseConfig;
import ua.expensetracker.model.User;

/** Зберігає та завантажує облікові записи користувачів у базі даних H2. */
public class H2UserRepository implements Repository<User> {

    /** Зберігає або оновлює обліковий запис користувача. */
    @Override
    public User save(User user) {
        String sql = """
                MERGE INTO users (id, username, password_hash, base_currency, locale)
                KEY (id)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, user.id());
            stmt.setString(2, user.username());
            stmt.setString(3, user.passwordHash());
            stmt.setString(4, user.baseCurrency().getCurrencyCode());
            stmt.setString(5, user.locale().toLanguageTag());
            stmt.executeUpdate();
            return user;
        } catch (SQLException e) {
            throw new RepositoryException("Не вдалося зберегти користувача в БД", e);
        }
    }

    /** Шукає користувача за ідентифікатором. */
    @Override
    public Optional<User> findById(Long id) {
        String sql = "SELECT id, username, password_hash, base_currency, locale FROM users WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Помилка пошуку користувача за id", e);
        }
    }

    /** Завантажує всіх користувачів, упорядкованих за ідентифікатором. */
    @Override
    public List<User> findAll() {
        String sql = "SELECT id, username, password_hash, base_currency, locale FROM users ORDER BY id";
        List<User> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Помилка завантаження користувачів із БД", e);
        }
    }

    /** Видаляє користувача за ідентифікатором. */
    @Override
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Помилка видалення користувача з БД", e);
        }
    }

    /** Перетворює поточний рядок результату SQL на користувача. */
    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                Currency.getInstance(rs.getString("base_currency")),
                Locale.forLanguageTag(rs.getString("locale"))
        );
    }
}
