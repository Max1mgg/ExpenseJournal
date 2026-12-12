package ua.expensetracker.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ua.expensetracker.config.DatabaseConfig;
import ua.expensetracker.model.Category;

/** Зберігає та завантажує категорії з бази даних H2. */
public class H2CategoryRepository implements Repository<Category> {

    /** Зберігає або оновлює категорію в базі даних. */
    @Override
    public Category save(Category category) {
        String sql = """
                MERGE INTO categories (id, user_id, parent_id, name)
                KEY (id)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, category.id());
            stmt.setLong(2, category.userId());
            if (category.parentId() != null) {
                stmt.setLong(3, category.parentId());
            } else {
                stmt.setNull(3, Types.BIGINT);
            }
            stmt.setString(4, category.name());
            stmt.executeUpdate();
            return category;
        } catch (SQLException e) {
            throw new RepositoryException("Не вдалося зберегти категорію в БД", e);
        }
    }

    /** Шукає категорію за ідентифікатором. */
    @Override
    public Optional<Category> findById(Long id) {
        String sql = "SELECT id, user_id, parent_id, name FROM categories WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Помилка пошуку категорії за id", e);
        }
    }

    /** Завантажує всі категорії, впорядковані за ідентифікатором. */
    @Override
    public List<Category> findAll() {
        String sql = "SELECT id, user_id, parent_id, name FROM categories ORDER BY id";
        List<Category> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Помилка завантаження категорій із БД", e);
        }
    }

    /** Видаляє категорію за ідентифікатором. */
    @Override
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM categories WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Помилка видалення категорії з БД", e);
        }
    }

    /** Перетворює поточний рядок результату SQL на категорію. */
    private Category mapRow(ResultSet rs) throws SQLException {
        long parentRaw = rs.getLong("parent_id");
        Long parentId = rs.wasNull() ? null : parentRaw;
        return new Category(
                rs.getLong("id"),
                rs.getLong("user_id"),
                parentId,
                rs.getString("name")
        );
    }
}
