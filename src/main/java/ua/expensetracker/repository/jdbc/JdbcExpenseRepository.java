package ua.expensetracker.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.model.Money;
import ua.expensetracker.repository.Repository;

public final class JdbcExpenseRepository implements Repository<Expense> {
    private static final String SELECT_EXPENSES = "SELECT e.id,e.user_id,e.wallet_id,e.category_id,e.subcategory_id,e.amount,e.currency,e.expense_date,"
            + "e.description,e.counterparty,e.location,e.status,c.name AS category_name FROM expenses e "
            + "JOIN categories c ON c.id=e.category_id";
    private static final String FIND_BY_ID_SQL = SELECT_EXPENSES + " WHERE e.id=?";
    private static final String FIND_ALL_SQL = SELECT_EXPENSES + " ORDER BY e.expense_date DESC,e.id DESC";
    private final Supplier<Connection> connections;
    public JdbcExpenseRepository(Supplier<Connection> connections) { this.connections = connections; }

    @Override public Expense save(Expense expense) {
        String sql = "INSERT INTO expenses (id,user_id,wallet_id,category_id,subcategory_id,amount,currency,expense_date," 
                + "description,counterparty,location,status) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, expense.id());
            statement.setLong(2, expense.userId());
            statement.setLong(3, expense.walletId());
            statement.setLong(4, expense.category().id());
            if (expense.subcategoryId() == null) statement.setNull(5, java.sql.Types.BIGINT);
            else statement.setLong(5, expense.subcategoryId());
            statement.setBigDecimal(6, expense.money().amount());
            statement.setString(7, expense.money().currency().getCurrencyCode());
            statement.setObject(8, expense.date());
            statement.setString(9, expense.description());
            statement.setString(10, expense.counterparty());
            statement.setString(11, expense.location());
            statement.setString(12, expense.status().name());
            statement.executeUpdate();
            return expense;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not save expense", exception);
        }
    }

    @Override public Optional<Expense> findById(Long id) {
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_SQL)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) { return result.next() ? Optional.of(map(result)) : Optional.empty(); }
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not find expense", exception);
        }
    }

    @Override public List<Expense> findAll() {
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(FIND_ALL_SQL);
             ResultSet result = statement.executeQuery()) {
            List<Expense> expenses = new ArrayList<>();
            while (result.next()) expenses.add(map(result));
            return expenses;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not list expenses", exception);
        }
    }

    @Override public boolean deleteById(Long id) {
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement("DELETE FROM expenses WHERE id=?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not delete expense", exception);
        }
    }

    private Expense map(ResultSet result) throws SQLException {
        long userId = result.getLong("user_id");
        Category category = new Category(result.getLong("category_id"), userId, null, result.getString("category_name"));
        long subcategory = result.getLong("subcategory_id");
        Long subcategoryId = result.wasNull() ? null : subcategory;
        return Expense.builder().id(result.getLong("id")).userId(userId).walletId(result.getLong("wallet_id"))
                .money(new Money(result.getBigDecimal("amount"), Currency.getInstance(result.getString("currency").trim())))
                .date(result.getObject("expense_date", LocalDate.class)).category(category).subcategoryId(subcategoryId)
                .description(result.getString("description")).counterparty(result.getString("counterparty"))
                .location(result.getString("location")).status(ExpenseStatus.valueOf(result.getString("status"))).build();
    }
}
