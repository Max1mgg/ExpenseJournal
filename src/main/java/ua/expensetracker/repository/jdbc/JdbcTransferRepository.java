package ua.expensetracker.repository.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Currency;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import ua.expensetracker.model.Money;

/** Performs both wallet updates and transfer history insertion in one JDBC transaction. */
public final class JdbcTransferRepository {
    private final Supplier<Connection> connections;
    public JdbcTransferRepository(Supplier<Connection> connections) { this.connections = Objects.requireNonNull(connections); }

    public void transfer(long userId, long fromWalletId, long toWalletId, Money amount, String note) {
        if (userId < 1 || fromWalletId == toWalletId) throw new IllegalArgumentException("Invalid transfer wallets");
        Objects.requireNonNull(amount);
        if (amount.amount().signum() <= 0) throw new IllegalArgumentException("Transfer amount must be positive");
        try (Connection connection = connections.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                Map<Long, WalletBalance> wallets = lockWallets(connection, userId, fromWalletId, toWalletId);
                WalletBalance from = wallets.get(fromWalletId);
                WalletBalance to = wallets.get(toWalletId);
                if (from == null || to == null) throw new IllegalArgumentException("Wallet not found for this user");
                if (!from.currency.equals(to.currency) || !from.currency.equals(amount.currency())) {
                    throw new IllegalArgumentException("Transfer wallets and amount must use the same currency");
                }
                if (from.balance.compareTo(amount.amount()) < 0) throw new IllegalArgumentException("Недостатньо коштів");
                updateBalance(connection, fromWalletId, from.balance.subtract(amount.amount()));
                updateBalance(connection, toWalletId, to.balance.add(amount.amount()));
                insertTransfer(connection, fromWalletId, toWalletId, amount, note);
                connection.commit();
            } catch (SQLException | RuntimeException failure) {
                connection.rollback();
                throw failure;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Transfer transaction failed", exception);
        }
    }

    private Map<Long, WalletBalance> lockWallets(Connection connection, long userId, long first, long second) throws SQLException {
        long low = Math.min(first, second);
        long high = Math.max(first, second);
        String sql = "SELECT id,currency,balance FROM wallets WHERE user_id=? AND id IN (?,?) ORDER BY id FOR UPDATE";
        Map<Long, WalletBalance> result = new HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, low);
            statement.setLong(3, high);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.put(rows.getLong("id"), new WalletBalance(
                        Currency.getInstance(rows.getString("currency").trim()), rows.getBigDecimal("balance")));
            }
        }
        return result;
    }

    private void updateBalance(Connection connection, long walletId, BigDecimal balance) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE wallets SET balance=? WHERE id=?")) {
            statement.setBigDecimal(1, balance);
            statement.setLong(2, walletId);
            if (statement.executeUpdate() != 1) throw new SQLException("Wallet disappeared during transfer");
        }
    }

    private void insertTransfer(Connection connection, long from, long to, Money amount, String note) throws SQLException {
        String sql = "INSERT INTO transfers (from_wallet_id,to_wallet_id,amount,currency,note) VALUES (?,?,?,?,?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, from);
            statement.setLong(2, to);
            statement.setBigDecimal(3, amount.amount());
            statement.setString(4, amount.currency().getCurrencyCode());
            statement.setString(5, note);
            statement.executeUpdate();
        }
    }

    private record WalletBalance(Currency currency, BigDecimal balance) { }
}
