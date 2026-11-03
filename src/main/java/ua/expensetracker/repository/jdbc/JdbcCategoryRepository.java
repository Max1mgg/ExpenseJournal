package ua.expensetracker.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import ua.expensetracker.model.Category;
import ua.expensetracker.repository.Repository;

public final class JdbcCategoryRepository implements Repository<Category> {
    private final Supplier<Connection> connections;
    public JdbcCategoryRepository(Supplier<Connection> connections) { this.connections = connections; }

    @Override public Category save(Category category) {
        String sql = "INSERT INTO categories (id,user_id,parent_id,name) VALUES (?,?,?,?)";
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, category.id());
            statement.setLong(2, category.userId());
            if (category.parentId() == null) statement.setNull(3, java.sql.Types.BIGINT);
            else statement.setLong(3, category.parentId());
            statement.setString(4, category.name());
            statement.executeUpdate();
            return category;
        } catch (SQLException exception) {
            throw new JdbcRepositoryException("Could not save category", exception);
        }
    }

    @Override public Optional<Category> findById(Long id) {
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(
                "SELECT id,user_id,parent_id,name FROM categories WHERE id=?")) {
            statement.setLong(1, id);
            try (ResultSet row = statement.executeQuery()) { return row.next() ? Optional.of(map(row)) : Optional.empty(); }
        } catch (SQLException exception) { throw new JdbcRepositoryException("Could not find category", exception); }
    }

    @Override public List<Category> findAll() {
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement(
                "SELECT id,user_id,parent_id,name FROM categories ORDER BY id"); ResultSet rows = statement.executeQuery()) {
            List<Category> categories = new ArrayList<>();
            while (rows.next()) categories.add(map(rows));
            return categories;
        } catch (SQLException exception) { throw new JdbcRepositoryException("Could not list categories", exception); }
    }

    @Override public boolean deleteById(Long id) {
        try (Connection connection = connections.get(); PreparedStatement statement = connection.prepareStatement("DELETE FROM categories WHERE id=?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) { throw new JdbcRepositoryException("Could not delete category", exception); }
    }

    private Category map(ResultSet row) throws SQLException {
        long parent = row.getLong("parent_id");
        return new Category(row.getLong("id"), row.getLong("user_id"), row.wasNull() ? null : parent, row.getString("name"));
    }
}
