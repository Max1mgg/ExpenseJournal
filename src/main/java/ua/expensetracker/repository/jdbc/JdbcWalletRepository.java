package ua.expensetracker.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.Repository;

public final class JdbcWalletRepository implements Repository<Wallet> {
    private final Supplier<Connection> connections;

    public JdbcWalletRepository(Supplier<Connection> connections) { this.connections = connections; }

    @Override public Wallet save(Wallet wallet) {
        String sql = "INSERT INTO wallets (id,user_id,name,currency,balance) VALUES (?,?,?,?,?) "
                + "ON CONFLICT (id) DO UPDATE SET name=EXCLUDED.name,balance=EXCLUDED.balance";
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, wallet.id());
            statement.setLong(2, wallet.userId());
            statement.setString(3, wallet.name());
            statement.setString(4, wallet.currency().getCurrencyCode());
            statement.setBigDecimal(5, wallet.balance().amount());
            statement.executeUpdate();
            return wallet;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not save wallet", exception);
        }
    }

    @Override public Optional<Wallet> findById(Long id) {
        String sql = "SELECT id,user_id,name,currency,balance FROM wallets WHERE id=?";
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not find wallet", exception);
        }
    }

    @Override public List<Wallet> findAll() {
        String sql = "SELECT id,user_id,name,currency,balance FROM wallets ORDER BY id";
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Wallet> wallets = new ArrayList<>();
            while (result.next()) wallets.add(map(result));
            return wallets;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not list wallets", exception);
        }
    }

    @Override public boolean deleteById(Long id) {
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement("DELETE FROM wallets WHERE id=?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not delete wallet", exception);
        }
    }

    private Wallet map(ResultSet result) throws SQLException {
        Currency currency = Currency.getInstance(result.getString("currency").trim());
        return new Wallet(result.getLong("id"), result.getLong("user_id"), result.getString("name"), currency,
                new Money(result.getBigDecimal("balance"), currency));
    }
}
