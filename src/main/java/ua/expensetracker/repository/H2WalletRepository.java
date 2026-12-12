package ua.expensetracker.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import ua.expensetracker.config.DatabaseConfig;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;

/** Зберігає та завантажує гаманці з бази даних H2. */
public class H2WalletRepository implements Repository<Wallet> {

    /** Зберігає або оновлює гаманець у базі даних. */
    @Override
    public Wallet save(Wallet wallet) {
        String sql = """
                MERGE INTO wallets (id, user_id, name, currency, balance)
                KEY (id)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, wallet.id());
            stmt.setLong(2, wallet.userId());
            stmt.setString(3, wallet.name());
            stmt.setString(4, wallet.currency().getCurrencyCode());
            stmt.setBigDecimal(5, wallet.balance().amount());
            stmt.executeUpdate();
            return wallet;
        } catch (SQLException e) {
            throw new RepositoryException("Не вдалося зберегти гаманець у БД", e);
        }
    }

    /** Шукає гаманець за ідентифікатором. */
    @Override
    public Optional<Wallet> findById(Long id) {
        String sql = "SELECT id, user_id, name, currency, balance FROM wallets WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Помилка пошуку гаманця за id", e);
        }
    }

    /** Завантажує всі гаманці, впорядковані за ідентифікатором. */
    @Override
    public List<Wallet> findAll() {
        String sql = "SELECT id, user_id, name, currency, balance FROM wallets ORDER BY id";
        List<Wallet> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Помилка завантаження гаманців із БД", e);
        }
    }

    /** Видаляє гаманець за ідентифікатором. */
    @Override
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM wallets WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Помилка видалення гаманця з БД", e);
        }
    }

    /** Перетворює рядок результату SQL на гаманець разом із його балансом. */
    private Wallet mapRow(ResultSet rs) throws SQLException {
        Currency currency = Currency.getInstance(rs.getString("currency"));
        return new Wallet(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("name"),
                currency,
                new Money(rs.getBigDecimal("balance"), currency)
        );
    }
}
