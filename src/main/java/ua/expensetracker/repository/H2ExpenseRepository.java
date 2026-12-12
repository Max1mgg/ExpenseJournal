package ua.expensetracker.repository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import ua.expensetracker.config.DatabaseConfig;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.model.Money;

/** Зберігає та завантажує витрати разом із категоріями з бази даних H2. */
public class H2ExpenseRepository implements Repository<Expense> {

    private static final String SELECT_BASE = """
            SELECT e.id, e.user_id, e.wallet_id, e.category_id, e.subcategory_id,
                   e.amount, e.currency, e.expense_date, e.description,
                   e.counterparty, e.location, e.status,
                   c.user_id AS cat_user_id, c.parent_id AS cat_parent_id, c.name AS cat_name
            FROM expenses e
            JOIN categories c ON e.category_id = c.id
            """;

    /** Зберігає або оновлює витрату в базі даних. */
    @Override
    public Expense save(Expense expense) {
        String sql = """
                MERGE INTO expenses (id, user_id, wallet_id, category_id, subcategory_id,
                                     amount, currency, expense_date, description,
                                     counterparty, location, status)
                KEY (id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, expense.id());
            stmt.setLong(2, expense.userId());
            stmt.setLong(3, expense.walletId());
            stmt.setLong(4, expense.category().id());
            if (expense.subcategoryId() != null) {
                stmt.setLong(5, expense.subcategoryId());
            } else {
                stmt.setNull(5, Types.BIGINT);
            }
            stmt.setBigDecimal(6, expense.money().amount());
            stmt.setString(7, expense.money().currency().getCurrencyCode());
            stmt.setDate(8, Date.valueOf(expense.date()));
            stmt.setString(9, expense.description());
            stmt.setString(10, expense.counterparty());
            stmt.setString(11, expense.location());
            stmt.setString(12, expense.status().name());
            stmt.executeUpdate();
            return expense;
        } catch (SQLException e) {
            throw new RepositoryException("Не вдалося зберегти витрату в БД", e);
        }
    }

    /** Шукає витрату за ідентифікатором. */
    @Override
    public Optional<Expense> findById(Long id) {
        String sql = SELECT_BASE + " WHERE e.id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Помилка пошуку витрати за id", e);
        }
    }

    /** Завантажує всі витрати у зворотному хронологічному порядку. */
    @Override
    public List<Expense> findAll() {
        String sql = SELECT_BASE + " ORDER BY e.expense_date DESC, e.id DESC";
        List<Expense> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Помилка завантаження витрат із БД", e);
        }
    }

    /** Видаляє витрату за ідентифікатором. */
    @Override
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM expenses WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Помилка видалення витрати з БД", e);
        }
    }

    /** Завантажує витрати користувача у зворотному хронологічному порядку. */
    @Override public List<Expense> findByUserId(long userId) {
        List<Expense> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BASE + " WHERE e.user_id = ? ORDER BY e.expense_date DESC, e.id DESC")) {
            stmt.setLong(1, userId);
            try (ResultSet rs = stmt.executeQuery()) { while (rs.next()) list.add(mapRow(rs)); }
            return list;
        } catch (SQLException e) { throw new RepositoryException("Помилка пошуку витрат користувача", e); }
    }

    /** Перетворює рядок результату SQL на повний об’єкт витрати. */
    private Expense mapRow(ResultSet rs) throws SQLException {
        long catParentRaw = rs.getLong("cat_parent_id");
        Long catParentId = rs.wasNull() ? null : catParentRaw;

        Category category = new Category(
                rs.getLong("category_id"),
                rs.getLong("cat_user_id"),
                catParentId,
                rs.getString("cat_name")
        );

        long subRaw = rs.getLong("subcategory_id");
        Long subcategoryId = rs.wasNull() ? null : subRaw;

        Currency currency = Currency.getInstance(rs.getString("currency"));
        Money money = new Money(rs.getBigDecimal("amount"), currency);

        Expense.Builder builder = Expense.builder()
                .id(rs.getLong("id"))
                .userId(rs.getLong("user_id"))
                .walletId(rs.getLong("wallet_id"))
                .money(money)
                .date(rs.getDate("expense_date").toLocalDate())
                .category(category)
                .description(rs.getString("description"))
                .counterparty(rs.getString("counterparty"))
                .location(rs.getString("location"))
                .status(ExpenseStatus.valueOf(rs.getString("status")));

        if (subcategoryId != null) {
            builder.subcategoryId(subcategoryId);
        }
        return builder.build();
    }
}
